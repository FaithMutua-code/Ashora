package com.timer.ashora.ui.screens

import com.timer.ashora.ui.components.AshoraIcons
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.timer.ashora.AppContainer
import com.timer.ashora.data.model.AsherActivity
import com.timer.ashora.data.model.RoomTheme
import com.timer.ashora.data.model.durationLabel
import com.timer.ashora.data.model.formatClockLong
import com.timer.ashora.data.model.formatMinutes
import com.timer.ashora.timer.TimerPhase
import com.timer.ashora.ui.asher.AsherScene
import com.timer.ashora.ui.components.AshoraCard
import com.timer.ashora.ui.components.AshoraTopBar
import com.timer.ashora.ui.components.FocusModeBanner
import com.timer.ashora.ui.components.PawPointsChip
import com.timer.ashora.ui.components.WheelTimePickerDialog
import com.timer.ashora.ui.components.drawCatEars
import com.timer.ashora.ui.components.ringEarInset
import com.timer.ashora.ui.viewmodel.AshoraViewModelFactory
import com.timer.ashora.ui.viewmodel.TimerViewModel

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TimerScreen(
    container: AppContainer,
    onOpenTasks: () -> Unit,
) {
    val viewModel: TimerViewModel = viewModel(factory = AshoraViewModelFactory(container))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showCustomPicker by remember { mutableStateOf(false) }

    if (showCustomPicker) {
        WheelTimePickerDialog(
            initialSeconds = state.timer.focusSeconds,
            onDismiss = { showCustomPicker = false },
            onConfirm = { seconds ->
                viewModel.selectDuration(seconds)
                showCustomPicker = false
            },
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { }

    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 26.dp),
    ) {
        AshoraTopBar(
            title = "Focus timer",
            subtitle = when {
                state.timer.isRunning -> "${state.timer.activity.label} in progress"
                state.isBreak -> "Break time, stretch a little"
                else -> "Pick what Asher should do with you"
            },
            actions = { PawPointsChip(points = state.settings.pawPoints) },
        )

        if (state.inFocus) {
            Box(Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
                FocusModeBanner(
                    dndActive = state.dnd.active,
                    activity = state.timer.activity,
                    taskTitle = state.timer.taskTitle,
                    elapsedSeconds = state.timer.elapsedSeconds,
                )
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(AsherActivity.entries.toList()) { activity ->
                ActivityChip(
                    activity = activity,
                    selected = state.timer.activity == activity,
                    enabled = !state.timer.isRunning,
                    onClick = { viewModel.selectActivity(activity) },
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Box(Modifier.padding(horizontal = 18.dp)) {
            AsherScene(
                activity = if (state.isBreak) AsherActivity.REST else state.timer.activity,
                roomTheme = RoomTheme.fromId(state.settings.roomTheme),
                accessory = state.settings.equippedAccessory,
                toy = state.settings.equippedToy,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(Modifier.height(18.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TimerDial(
                progress = state.timer.progress,
                timeLabel = formatClockLong(state.timer.remainingSeconds),
                phaseLabel = if (state.isBreak) "Break" else "Focus",
                subLabel = "${durationLabel(state.timer.plannedSeconds)} session",
                modifier = Modifier.size(238.dp),
                isBreak = state.isBreak,
            )

            Spacer(Modifier.height(12.dp))

            if (state.timer.taskTitle.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = "with: ${state.timer.taskTitle}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(10.dp))
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val total = state.settings.sessionsBeforeLongBreak.coerceAtLeast(1)
                val done = state.timer.completedFocusInCycle % total
                repeat(total) { index ->
                    Box(
                        Modifier
                            .size(9.dp)
                            .background(
                                color = if (index < done) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                shape = CircleShape,
                            ),
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "long break after $total",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(16.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = {
                        ensureNotificationPermission()
                        if (!state.timer.hasStarted) {
                            viewModel.start()
                        } else {
                            viewModel.toggle()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                    ),
                ) {
                    Icon(
                        imageVector = when {
                            state.timer.isRunning -> AshoraIcons.Pause
                            state.timer.hasStarted -> Icons.Filled.PlayArrow
                            else -> Icons.Filled.PlayArrow
                        },
                        contentDescription = null,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            state.timer.isRunning -> "Pause"
                            state.timer.hasStarted -> "Resume"
                            else -> "Start"
                        },
                    )
                }
                FilledTonalButton(
                    onClick = { viewModel.reset() },
                    enabled = state.timer.hasStarted || state.timer.isRunning,
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Reset")
                }
                OutlinedButton(
                    onClick = {
                        if (state.isBreak) viewModel.skipBreak() else viewModel.endSession()
                    },
                    enabled = state.timer.hasStarted || state.timer.isRunning || state.isBreak,
                ) {
                    Icon(
                        imageVector = if (state.isBreak) AshoraIcons.SkipNext else Icons.Filled.Close,
                        contentDescription = if (state.isBreak) "Skip break" else "End session",
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // The length pickers are locked while focusing, so hide them then.
            if (!state.inFocus) {
            val presets = listOf(15, 25, 45, 60)
            val chosenSeconds = state.timer.focusSeconds
            val customDuration = chosenSeconds !in presets.map { it * 60 }
            val locked = state.timer.hasStarted || state.timer.isRunning || state.isBreak
            AshoraCard(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Session length",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = durationLabel(chosenSeconds),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.forEach { minutes ->
                        PresetChip(
                            label = "${minutes}m",
                            selected = !customDuration && chosenSeconds == minutes * 60,
                            enabled = !locked,
                            onClick = { viewModel.selectDuration(minutes * 60) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                PresetChip(
                    label = if (customDuration) {
                        "Custom \u00B7 ${durationLabel(chosenSeconds)}"
                    } else {
                        "Custom time"
                    },
                    selected = customDuration,
                    enabled = !locked,
                    onClick = { showCustomPicker = true },
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Presets are quick picks \u2014 Custom time scrolls to any hours, minutes and seconds.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Break ${state.settings.shortBreakMinutes}m \u00B7 long break ${state.settings.longBreakMinutes}m \u2014 change these in Settings.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            }

            Spacer(Modifier.height(12.dp))

            AshoraCard(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Today",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${formatMinutes(state.todayMinutes)} focused \u00B7 ${state.todaySessions} sessions",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FilledTonalButton(onClick = onOpenTasks) {
                        Text("Tasks")
                    }
                }
                if (state.timer.isRunning) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "The timer keeps counting accurately even if you leave Ashora or lock your phone.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Start,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            if (state.timer.readyForNextPhase) {
                Text(
                    text = if (state.timer.phase == TimerPhase.BREAK) {
                        "Focus complete \u2014 Asher would love a short break with you."
                    } else {
                        "Break finished. Ready for another round?"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun ActivityChip(
    activity: AsherActivity,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surface
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Surface(
        modifier = Modifier.clickable(enabled = enabled) { onClick() },
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = if (selected) null else androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = activity.emoji, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.width(6.dp))
            Text(
                text = activity.label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
            )
        }
    }
}

@Composable
private fun PresetChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.clickable(enabled = enabled) { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
        )
    }
}

@Composable
private fun TimerDial(
    progress: Float,
    timeLabel: String,
    phaseLabel: String,
    subLabel: String,
    modifier: Modifier = Modifier,
    isBreak: Boolean,
) {
    val primary = if (isBreak) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val track = MaterialTheme.colorScheme.surfaceVariant
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val strokeWidth = size.minDimension * 0.06f
            val arcInset = ringEarInset(size, strokeWidth)
            val arcSize = Size(size.width - arcInset * 2, size.height - arcInset * 2)
            drawArc(
                color = track,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(arcInset, arcInset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(primary.copy(alpha = 0.65f), primary, tertiary),
                ),
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(arcInset, arcInset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
            drawCatEars(
                ringRadius = arcSize.minDimension / 2f,
                strokeWidth = strokeWidth,
                outerColor = primary,
                innerColor = tertiary,
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = phaseLabel.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = primary,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = timeLabel,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

