package com.timer.ashora.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Ashora's original caramel, used when no custom accent has been chosen. */
val DefaultAccent = Color(0xFFA9744F)

/**
 * A full colour picker: a hue wheel strip plus a saturation / brightness square,
 * with a live preview of the accent before it is applied to the app.
 */
@Composable
fun AccentColorPicker(
    current: Int,
    onApply: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val base = if (current == 0) DefaultAccent else Color(current)
    val initialHsv = remember(current) {
        FloatArray(3).also { hsv ->
            android.graphics.Color.colorToHSV(base.toArgb(), hsv)
            if (hsv[1] < 0.05f) hsv[1] = 0.45f
        }
    }
    var hue by remember(current) { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember(current) { mutableFloatStateOf(initialHsv[1]) }
    var brightness by remember(current) { mutableFloatStateOf(initialHsv[2]) }

    val picked = remember(hue, saturation, brightness) {
        Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, brightness)))
    }

    Column(modifier = modifier) {
        Text(
            text = "Your colour",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "Buttons, highlights and the timer ring follow this shade.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PreviewSwatch("Accent", picked, modifier = Modifier.weight(1f))
            PreviewSwatch(
                label = "Soft",
                color = lerp(picked, Color.White, if (picked.luminance() > 0.75f) 0.55f else 0.76f),
                modifier = Modifier.weight(1f),
            )
            PreviewSwatch(
                label = "Deep",
                color = lerp(picked, Color(0xFF1E1A18), 0.28f),
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(12.dp))

        // Saturation (x) and brightness (y).
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(18.dp))
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        saturation = (down.position.x / size.width).coerceIn(0f, 1f)
                        brightness = 1f - (down.position.y / size.height).coerceIn(0f, 1f)
                        down.consume()
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.pressed } ?: break
                            saturation = (change.position.x / size.width).coerceIn(0f, 1f)
                            brightness = 1f - (change.position.y / size.height).coerceIn(0f, 1f)
                            change.consume()
                        }
                    }
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color.White, Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, 1f)))),
                    ),
                )
                drawRect(brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                drawCircle(
                    color = Color.White,
                    radius = 8.dp.toPx(),
                    center = Offset(saturation * size.width, (1f - brightness) * size.height),
                    style = Stroke(width = 3.dp.toPx()),
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Hue strip.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .clip(RoundedCornerShape(50))
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        hue = (down.position.x / size.width).coerceIn(0f, 1f) * 360f
                        down.consume()
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.pressed } ?: break
                            hue = (change.position.x / size.width).coerceIn(0f, 1f) * 360f
                            change.consume()
                        }
                    }
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        (0..6).map { step ->
                            Color(
                                android.graphics.Color.HSVToColor(
                                    floatArrayOf(step * 60f, 0.92f, 0.98f),
                                ),
                            )
                        },
                    ),
                )
                drawCircle(
                    color = Color.White,
                    radius = 10.dp.toPx(),
                    center = Offset((hue / 360f) * size.width, size.height / 2f),
                    style = Stroke(width = 3.dp.toPx()),
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "#%06X".format(picked.toArgb() and 0xFFFFFF),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { onApply(0) }) { Text("Reset") }
            Spacer(Modifier.width(6.dp))
            Button(onClick = { onApply(picked.toArgb()) }) { Text("Apply colour") }
        }
    }
}

@Composable
private fun PreviewSwatch(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val content = if (color.luminance() > 0.55f) Color(0xFF2A201A) else Color(0xFFFDF6EC)
    Surface(
        modifier = modifier.height(54.dp),
        shape = RoundedCornerShape(16.dp),
        color = color,
        tonalElevation = 0.dp,
    ) {
        Box(Modifier.padding(8.dp), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = content,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Simple dot used to show which accent is active in Settings. */
@Composable
fun AccentDot(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(color)
            .padding(1.dp),
    )
}

internal fun Int.brightnessPercent(): Int =
    ((Color(this).luminance() * 100).roundToInt()).coerceIn(0, 100)
