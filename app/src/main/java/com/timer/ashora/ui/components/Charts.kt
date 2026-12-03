package com.timer.ashora.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.timer.ashora.data.model.ActivityShare
import com.timer.ashora.data.model.DayFocus
import com.timer.ashora.data.model.formatMinutes
import com.timer.ashora.ui.theme.LocalAshoraExtras
import java.time.format.DateTimeFormatter
import kotlin.math.max

@Composable
fun WeeklyFocusChart(
    week: List<DayFocus>,
    goalMinutes: Int,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val track = MaterialTheme.colorScheme.surfaceVariant
    val outline = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    val maxValue = max(goalMinutes, week.maxOfOrNull { it.minutes } ?: 0).coerceAtLeast(30)

    Column(modifier) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(150.dp),
        ) {
            if (week.isEmpty()) return@Canvas
            val slot = size.width / week.size
            val barWidth = slot * 0.42f
            val radius = CornerRadius(barWidth / 2f, barWidth / 2f)

            val goalY = size.height - (goalMinutes.toFloat() / maxValue) * size.height
            drawLine(
                color = outline,
                start = Offset(0f, goalY),
                end = Offset(size.width, goalY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
            )

            week.forEachIndexed { index, day ->
                val x = slot * index + (slot - barWidth) / 2f
                drawRoundRect(
                    color = track.copy(alpha = 0.55f),
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = radius,
                )
                if (day.minutes > 0) {
                    val height = (day.minutes.toFloat() / maxValue) * size.height
                    val isToday = index == week.lastIndex
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = if (isToday) {
                                listOf(primary, primary.copy(alpha = 0.7f))
                            } else {
                                listOf(secondary.copy(alpha = 0.95f), secondary.copy(alpha = 0.55f))
                            },
                            startY = size.height - height,
                            endY = size.height,
                        ),
                        topLeft = Offset(x, size.height - height),
                        size = Size(barWidth, height),
                        cornerRadius = radius,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth()) {
            week.forEachIndexed { index, day ->
                Text(
                    text = day.date.format(DateTimeFormatter.ofPattern("EE")).take(2),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (index == week.lastIndex) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun ActivityBreakdown(
    activities: List<ActivityShare>,
    modifier: Modifier = Modifier,
) {
    val total = activities.sumOf { it.minutes }
    val extras = LocalAshoraExtras.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (activities.isEmpty()) {
            Text(
                text = "No focus sessions yet \u2014 Asher is waiting for the first one.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }
        activities.take(5).forEachIndexed { index, share ->
            val color = extras.chart[index % extras.chart.size]
            Column {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = share.activity.emoji, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = share.activity.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = formatMinutes(share.minutes),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(5.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(50)),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(share.fraction(total).coerceIn(0.02f, 1f))
                            .height(8.dp)
                            .background(color, RoundedCornerShape(50)),
                    )
                }
            }
        }
    }
}

@Composable
fun GoalRing(
    progress: Float,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceVariant
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    Box(
        modifier = modifier.aspectRatio(1f),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
            val stroke = size.minDimension * 0.11f
            val arcInset = ringEarInset(size, stroke)
            val arcSize = Size(size.width - arcInset * 2, size.height - arcInset * 2)
            drawArc(
                color = track,
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = Offset(arcInset, arcInset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(primary, secondary, primary)),
                startAngle = 140f,
                sweepAngle = 260f * progress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(arcInset, arcInset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawCatEars(
                ringRadius = arcSize.minDimension / 2f,
                strokeWidth = stroke,
                outerColor = primary,
                innerColor = tertiary,
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun MiniBarChart(values: List<Int>, color: Color, modifier: Modifier = Modifier) {
    val maxValue = (values.maxOrNull() ?: 0).coerceAtLeast(1)
    Canvas(
        modifier
            .fillMaxWidth()
            .height(36.dp),
    ) {
        if (values.isEmpty()) return@Canvas
        val slot = size.width / values.size
        val barWidth = slot * 0.5f
        values.forEachIndexed { index, value ->
            val height = (value.toFloat() / maxValue) * size.height
            drawRoundRect(
                color = if (height <= 0f) color.copy(alpha = 0.18f) else color.copy(alpha = 0.85f),
                topLeft = Offset(slot * index + (slot - barWidth) / 2f, size.height - height.coerceAtLeast(2f)),
                size = Size(barWidth, height.coerceAtLeast(2f)),
                cornerRadius = CornerRadius(barWidth / 2, barWidth / 2),
            )
        }
    }
}
