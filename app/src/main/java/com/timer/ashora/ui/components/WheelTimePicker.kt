package com.timer.ashora.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.timer.ashora.data.model.durationLabel
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Wheel-style duration picker: three independent scrollable wheels for hours,
 * minutes and seconds, with the chosen number large and its neighbours faded.
 */
@Composable
fun WheelTimePickerDialog(
    initialSeconds: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var hours by remember { mutableIntStateOf((initialSeconds / 3600).coerceIn(0, MAX_HOURS)) }
    var minutes by remember { mutableIntStateOf(((initialSeconds % 3600) / 60).coerceIn(0, 59)) }
    var seconds by remember { mutableIntStateOf((initialSeconds % 60).coerceIn(0, 59)) }
    val total = hours * 3600 + minutes * 60 + seconds
    val valid = total >= MIN_SECONDS

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
        ) {
            Column(Modifier.padding(22.dp)) {
                Text(
                    text = "Custom time",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Scroll each wheel to pick your exact session length.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(18.dp))

                Box(Modifier.fillMaxWidth()) {
                    // The band behind the selected row.
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(WHEEL_ITEM_HEIGHT)
                            .align(Alignment.Center)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        WheelColumn(
                            values = (0..MAX_HOURS).map { it.toString().padStart(2, '0') },
                            selectedIndex = hours,
                            onSelected = { hours = it },
                            modifier = Modifier.weight(1f),
                        )
                        WheelDivider()
                        WheelColumn(
                            values = (0..59).map { it.toString().padStart(2, '0') },
                            selectedIndex = minutes,
                            onSelected = { minutes = it },
                            modifier = Modifier.weight(1f),
                        )
                        WheelDivider()
                        WheelColumn(
                            values = (0..59).map { it.toString().padStart(2, '0') },
                            selectedIndex = seconds,
                            onSelected = { seconds = it },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    WheelCaption("hours")
                    WheelCaption("minutes")
                    WheelCaption("seconds")
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = durationLabel(total),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
                if (!valid) {
                    Text(
                        text = "Choose at least $MIN_SECONDS seconds",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { onConfirm(total) }, enabled = valid) { Text("Set time") }
                }
            }
        }
    }
}

@Composable
private fun WheelDivider() {
    Text(
        text = ":",
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 2.dp),
    )
}

@Composable
private fun WheelCaption(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.width(80.dp),
    )
}

/**
 * One wheel. Dragging scrolls the values past the centre; releasing settles on
 * the nearest number, and a long drag keeps stepping while the finger moves.
 */
@Composable
private fun WheelColumn(
    values: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val itemPx = with(LocalDensity.current) { WHEEL_ITEM_HEIGHT.toPx() }
    var drag by remember { mutableFloatStateOf(0f) }
    val current by rememberUpdatedState(selectedIndex)

    Box(
        modifier = modifier
            .height(WHEEL_ITEM_HEIGHT * WHEEL_VISIBLE_ITEMS)
            .pointerInput(values.size) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        val steps = (drag / itemPx).roundToInt()
                        drag = 0f
                        if (steps != 0) {
                            onSelected((current - steps).coerceIn(0, values.lastIndex))
                        }
                    },
                    onDragCancel = { drag = 0f },
                ) { change, delta ->
                    change.consume()
                    drag += delta
                    // Step the wheel as soon as a whole row has been dragged, so a
                    // long swipe reaches far-away values without lifting a finger.
                    val whole = (drag / itemPx).toInt()
                    if (whole != 0) {
                        val next = (current - whole).coerceIn(0, values.lastIndex)
                        if (next != current) onSelected(next)
                        drag -= whole * itemPx
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        values.forEachIndexed { index, label ->
            val offset = (index - selectedIndex) * itemPx + drag
            if (abs(offset) > itemPx * 2.6f) return@forEachIndexed
            val distance = abs(offset / itemPx)
            Box(
                modifier = Modifier
                    .offset { IntOffset(0, offset.roundToInt()) }
                    .height(WHEEL_ITEM_HEIGHT)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = if (distance < 0.5f) {
                        MaterialTheme.typography.headlineSmall
                    } else {
                        MaterialTheme.typography.titleMedium
                    },
                    color = if (distance < 0.5f) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(
                            alpha = (0.62f - 0.16f * distance).coerceIn(0.18f, 0.62f),
                        )
                    },
                    fontWeight = if (distance < 0.5f) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.scale((1f - 0.14f * distance).coerceIn(0.72f, 1f)),
                )
            }
        }
        // Gentle fade at the top and bottom of the wheel.
        Box(
            Modifier
                .fillMaxWidth()
                .height(WHEEL_ITEM_HEIGHT * WHEEL_VISIBLE_ITEMS)
                .background(
                    Brush.verticalGradient(
                        0f to MaterialTheme.colorScheme.surface,
                        0.28f to MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                        0.72f to MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                        1f to MaterialTheme.colorScheme.surface,
                    ),
                ),
        )
    }
}

private val WHEEL_ITEM_HEIGHT: Dp = 40.dp
private const val WHEEL_VISIBLE_ITEMS = 5

const val MAX_HOURS = 12
const val MIN_SECONDS = 5
