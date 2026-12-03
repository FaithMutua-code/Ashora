package com.timer.ashora.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.cos
import kotlin.math.sin

/**
 * How far a ring has to sit inside its box so two ears fit above it.
 * Both dials use the same inset so their cat heads look like a matched pair.
 */
internal fun ringEarInset(size: Size, strokeWidth: Float): Float =
    strokeWidth / 2f + size.minDimension * 0.085f

/**
 * Two soft ears perched on a progress ring so it reads as Asher's head.
 * The base of each ear follows the ring's outer edge, so it merges seamlessly
 * with the arc; the inner ear is the same shape in the softer colour.
 * Callers grow the ring's box so this inset never shrinks the ring itself.
 */
internal fun DrawScope.drawCatEars(
    ringRadius: Float,
    strokeWidth: Float,
    outerColor: Color,
    innerColor: Color,
) {
    val extent = size.minDimension
    if (extent <= 0f) return

    val outerRadius = ringRadius + strokeWidth / 2f
    val earHeight = extent * 0.18f
    val topAngle = 270f

    fun at(degrees: Float, radius: Float): Offset {
        val radians = Math.toRadians(degrees.toDouble())
        return Offset(
            x = center.x + (radius * cos(radians)).toFloat(),
            y = center.y + (radius * sin(radians)).toFloat(),
        )
    }

    fun towards(degrees: Float, length: Float): Offset {
        val radians = Math.toRadians(degrees.toDouble())
        return Offset((length * cos(radians)).toFloat(), (length * sin(radians)).toFloat())
    }

    fun circleRect(radius: Float) = Rect(
        offset = Offset(center.x - radius, center.y - radius),
        size = Size(radius * 2f, radius * 2f),
    )

    /** A soft ear: a rounded base on the ring and two curved sides with a smooth tip. */
    fun earPath(baseAngle: Float, tipAngle: Float, halfBase: Float, height: Float): Path {
        val start = at(baseAngle - halfBase, outerRadius)
        val baseMid = at(baseAngle, outerRadius)
        val tip = baseMid + towards(tipAngle, height)
        // The right side lifts up the ear; mirroring this control point across
        // the tip keeps the very top perfectly smooth instead of pointed.
        val control = at(baseAngle + halfBase, outerRadius) +
            towards(tipAngle, height * 0.33f) +
            towards(baseAngle, height * 0.04f)
        val mirror = tip * 2f - control
        return Path().apply {
            arcTo(circleRect(outerRadius), baseAngle - halfBase, halfBase * 2f, true)
            quadraticBezierTo(control.x, control.y, tip.x, tip.y)
            quadraticBezierTo(mirror.x, mirror.y, start.x, start.y)
            close()
        }
    }

    listOf(-1f, 1f).forEach { side ->
        val baseAngle = topAngle + side * 42f
        val tipAngle = topAngle + side * 16f

        drawPath(earPath(baseAngle, tipAngle, 11f, earHeight), outerColor)
        drawPath(earPath(baseAngle, tipAngle, 6.5f, earHeight * 0.6f), innerColor)
    }
}
