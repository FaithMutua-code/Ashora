package com.timer.ashora.ui.asher

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * A tiny software pixel canvas. Everything Asher is made of is rasterised onto
 * this grid, which keeps his shapes soft and rounded while staying true pixel art.
 */
class PixelGrid(val width: Int, val height: Int) {

    val pixels = IntArray(width * height)

    fun set(x: Int, y: Int, color: Int) {
        if (x in 0 until width && y in 0 until height) {
            pixels[y * width + x] = color
        }
    }

    fun get(x: Int, y: Int): Int =
        if (x in 0 until width && y in 0 until height) pixels[y * width + x] else 0

    fun isOpaque(x: Int, y: Int): Boolean =
        (get(x, y) ushr 24) != 0

    fun rect(x: Int, y: Int, w: Int, h: Int, color: Int) {
        for (yy in y until y + h) {
            for (xx in x until x + w) {
                set(xx, yy, color)
            }
        }
    }

    fun ellipse(
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        color: Int,
        mask: BooleanArray? = null,
    ) {
        if (rx <= 0f || ry <= 0f) return
        val x0 = floor(cx - rx).toInt()
        val x1 = (cx + rx).toInt() + 1
        val y0 = floor(cy - ry).toInt()
        val y1 = (cy + ry).toInt() + 1
        for (y in y0..y1) {
            for (x in x0..x1) {
                if (x !in 0 until width || y !in 0 until height) continue
                val dx = (x + 0.5f - cx) / rx
                val dy = (y + 0.5f - cy) / ry
                if (dx * dx + dy * dy <= 1f) {
                    if (mask == null || mask[y * width + x]) set(x, y, color)
                }
            }
        }
    }

    fun triangle(
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        x3: Float,
        y3: Float,
        color: Int,
        mask: BooleanArray? = null,
    ) {
        val minX = floor(min(x1, min(x2, x3))).toInt()
        val maxX = floor(max(x1, max(x2, x3))).toInt() + 1
        val minY = floor(min(y1, min(y2, y3))).toInt()
        val maxY = floor(max(y1, max(y2, y3))).toInt() + 1
        for (y in minY..maxY) {
            for (x in minX..maxX) {
                val px = x + 0.5f
                val py = y + 0.5f
                val d1 = (px - x2) * (y1 - y2) - (x1 - x2) * (py - y2)
                val d2 = (px - x3) * (y2 - y3) - (x2 - x3) * (py - y3)
                val d3 = (px - x1) * (y3 - y1) - (x3 - x1) * (py - y1)
                val hasNeg = d1 < 0f || d2 < 0f || d3 < 0f
                val hasPos = d1 > 0f || d2 > 0f || d3 > 0f
                if (!(hasNeg && hasPos)) {
                    if (mask == null || (x in 0 until width && y in 0 until height && mask[y * width + x])) {
                        set(x, y, color)
                    }
                }
            }
        }
    }

    fun line(x0: Float, y0: Float, x1: Float, y1: Float, color: Int, thickness: Int = 1) {
        val steps = max(1, (max(kotlin.math.abs(x1 - x0), kotlin.math.abs(y1 - y0)) * 3f).toInt())
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val x = x0 + (x1 - x0) * t
            val y = y0 + (y1 - y0) * t
            if (thickness <= 1) {
                set(floor(x).toInt(), floor(y).toInt(), color)
            } else {
                ellipse(x, y, thickness / 2f, thickness / 2f, color)
            }
        }
    }

    /** Outline every silhouette edge so characters read cleanly at small sizes. */
    fun outline(color: Int) {
        val copy = pixels.copyOf()
        fun opaqueAt(x: Int, y: Int): Boolean {
            if (x < 0 || y < 0 || x >= width || y >= height) return false
            return (copy[y * width + x] ushr 24) != 0
        }
        for (y in 0 until height) {
            for (x in 0 until width) {
                if ((copy[y * width + x] ushr 24) != 0) continue
                val near = opaqueAt(x - 1, y) || opaqueAt(x + 1, y) ||
                    opaqueAt(x, y - 1) || opaqueAt(x, y + 1)
                if (near) set(x, y, color)
            }
        }
    }

    fun maskOfOpaque(): BooleanArray {
        val mask = BooleanArray(width * height)
        for (i in pixels.indices) {
            mask[i] = (pixels[i] ushr 24) != 0
        }
        return mask
    }

    fun toImageBitmap(): ImageBitmap {
        val bitmap = ImageBitmap(width, height)
        val canvas = Canvas(bitmap)
        val paint = Paint()
        paint.isAntiAlias = false
        for (y in 0 until height) {
            for (x in 0 until width) {
                val color = pixels[y * width + x]
                if ((color ushr 24) == 0) continue
                paint.color = Color(color)
                canvas.drawRect(x.toFloat(), y.toFloat(), x + 1f, y + 1f, paint)
            }
        }
        return bitmap
    }
}

internal fun mix(from: Int, to: Int, amount: Float): Int {
    val t = amount.coerceIn(0f, 1f)
    val a = ((from ushr 24) and 0xFF)
    val r = ((from shr 16) and 0xFF) + ((((to shr 16) and 0xFF) - ((from shr 16) and 0xFF)) * t).toInt()
    val g = ((from shr 8) and 0xFF) + ((((to shr 8) and 0xFF) - ((from shr 8) and 0xFF)) * t).toInt()
    val b = (from and 0xFF) + (((to and 0xFF) - (from and 0xFF)) * t).toInt()
    return (a shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)
}

internal fun darken(color: Int, amount: Float): Int = mix(color, 0xFF120E0B.toInt(), amount)

internal fun lighten(color: Int, amount: Float): Int = mix(color, 0xFFFFFFFF.toInt(), amount)
