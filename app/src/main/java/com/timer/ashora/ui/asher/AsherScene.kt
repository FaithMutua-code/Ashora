package com.timer.ashora.ui.asher

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.timer.ashora.data.model.AsherActivity
import com.timer.ashora.data.model.AsherMood
import com.timer.ashora.data.model.RoomTheme
import com.timer.ashora.ui.theme.PawGold
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Asher in his room. The pixel art is rendered once per pose and then brought to
 * life with breathing, blinking, tail sway and little floating particles.
 */
@Composable
fun AsherScene(
    activity: AsherActivity,
    modifier: Modifier = Modifier,
    roomTheme: RoomTheme = RoomTheme.CREAM,
    accessory: String? = null,
    toy: String? = null,
    mood: AsherMood = AsherMood.HAPPY,
    animate: Boolean = true,
    rounded: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val transition = rememberInfiniteTransition(label = "asher")

    val tailPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "tail",
    )
    val blinkPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Restart),
        label = "blink",
    )
    val bobPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(3800, easing = LinearEasing), RepeatMode.Restart),
        label = "bob",
    )
    val particlePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(6800, easing = LinearEasing), RepeatMode.Restart),
        label = "particles",
    )

    val tailFrame = if (animate) tailPhase.toInt().coerceIn(0, 2) else 0
    val blink = animate && blinkPhase > 0.955f
    val bitmap = remember(activity, roomTheme, dark, tailFrame, blink, accessory, mood, toy) {
        asherSceneBitmap(
            activity = activity,
            dark = dark,
            theme = roomTheme,
            tailFrame = tailFrame,
            blink = blink,
            accessory = accessory,
            mood = mood,
            toy = toy,
        )
    }

    val shape = if (rounded) RoundedCornerShape(26.dp) else RoundedCornerShape(0.dp)
    Box(
        modifier = modifier
            .aspectRatio(AsherArt.WIDTH.toFloat() / AsherArt.HEIGHT.toFloat())
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .then(
                if (onClick != null) {
                    Modifier.clickable { onClick() }
                } else {
                    Modifier
                },
            ),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val bob = if (animate) sin(bobPhase) * size.height * 0.008f else 0f
            drawImage(
                image = bitmap,
                dstOffset = IntOffset(0, bob.roundToInt()),
                dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                filterQuality = FilterQuality.None,
            )
            if (animate) {
                drawAmbientParticles(activity, mood, particlePhase, dark)
            }
        }
    }
}

private fun DrawScope.drawAmbientParticles(
    activity: AsherActivity,
    mood: AsherMood,
    phase: Float,
    dark: Boolean,
) {
    val sleeping = activity == AsherActivity.REST || mood == AsherMood.SLEEPY
    val unit = size.minDimension / AsherArt.WIDTH.toFloat()
    if (unit <= 0f) return

    repeat(4) { index ->
        val t = ((phase + index * 0.23f) % 1f)
        val baseX = 0.18f + 0.62f * (((index * 41) % 100) / 100f)
        val x = size.width * baseX + sin((t * PI * 2).toFloat()) * unit * 2f
        val y = size.height * (0.72f - 0.5f * t)
        val fade = (1f - t).coerceIn(0f, 1f)

        if (sleeping) {
            // Little rising "z" glyphs made of pixels.
            val color = if (dark) Color(0xFFF2E7DA) else Color(0xFF6B5B4C)
            drawRect(color = color.copy(alpha = fade), topLeft = Offset(x, y), size = Size(unit * 3f, unit))
            drawRect(color = color.copy(alpha = fade), topLeft = Offset(x + unit * 2f, y + unit * 2f), size = Size(unit * 1.4f, unit))
            drawRect(color = color.copy(alpha = fade), topLeft = Offset(x, y + unit * 3f), size = Size(unit * 3f, unit))
        } else {
            val color = when (activity) {
                AsherActivity.CLEANING -> Color(0xFFE8F3F2)
                AsherActivity.EXERCISE -> Color(0xFFB9DCE8)
                AsherActivity.COOKING -> Color(0xFFF6E3C8)
                AsherActivity.STUDY, AsherActivity.READING -> Color(0xFFE8CFA6)
                else -> PawGold
            }
            drawRect(
                color = color.copy(alpha = fade * 0.85f),
                topLeft = Offset(x, y),
                size = Size(unit * 1.6f, unit * 1.6f),
            )
            drawRect(
                color = color.copy(alpha = fade * 0.45f),
                topLeft = Offset(x + unit * 2.2f, y + unit * 2.4f),
                size = Size(unit, unit),
            )
        }
    }
}
