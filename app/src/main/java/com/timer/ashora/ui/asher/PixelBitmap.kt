package com.timer.ashora.ui.asher

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint

/** Rasterises a finished pixel grid into a bitmap for Compose to draw. */
fun PixelGrid.toImageBitmap(): ImageBitmap {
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
