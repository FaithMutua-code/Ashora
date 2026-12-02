package com.timer.ashora.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * A tiny, hand-drawn icon set: paw prints, a timer, a progress chart and a few
 * playback controls. Keeps the APK light and the visuals soft and rounded.
 */
object AshoraIcons {

    val Paw: ImageVector = filled(
        name = "AshoraPaw",
        pathData = "M12,13.4c-2.7,0 -5,1.7 -5,3.7c0,1.4 1.2,2.4 2.9,2.4c0.8,0 1.4,-0.2 " +
            "2.1,-0.2c0.7,0 1.3,0.2 2.1,0.2c1.7,0 2.9,-1 2.9,-2.4C17,15.1 14.7,13.4 " +
            "12,13.4z M7.1,10.1c-1,0 -1.8,0.9 -1.8,2.1s0.8,2.1 1.8,2.1s1.8,-0.9 " +
            "1.8,-2.1S8.1,10.1 7.1,10.1z M16.9,10.1c-1,0 -1.8,0.9 -1.8,2.1s0.8,2.1 " +
            "1.8,2.1s1.8,-0.9 1.8,-2.1S17.9,10.1 16.9,10.1z M9.6,5.2c-1,0 -1.9,1 " +
            "-1.9,2.3s0.9,2.3 1.9,2.3s1.9,-1 1.9,-2.3S10.6,5.2 9.6,5.2z " +
            "M14.4,5.2c-1,0 -1.9,1 -1.9,2.3s0.9,2.3 1.9,2.3s1.9,-1 1.9,-2.3S15.4,5.2 14.4,5.2z",
    )

    val Timer: ImageVector = stroked(
        name = "AshoraTimer",
        pathData = "M12,6.6a5.6,5.6 0 1,0 0,11.2a5.6,5.6 0 1,0 0,-11.2z " +
            "M12,10.4v4.2l3,1.6 M9.4,2.8h5.2",
    )

    val Insights: ImageVector = filled(
        name = "AshoraInsights",
        pathData = "M4.6,13.4h3.2v7.2h-3.2z M10.4,8.4h3.2v12.2h-3.2z " +
            "M16.2,3.4h3.2v17.2h-3.2z",
    )

    val Pause: ImageVector = filled(
        name = "AshoraPause",
        pathData = "M6.4,4.6h3.6v14.8h-3.6z M14.0,4.6h3.6v14.8h-3.6z",
    )

    val Remove: ImageVector = filled(
        name = "AshoraRemove",
        pathData = "M5,10.8h14v2.4h-14z",
    )

    val SkipNext: ImageVector = filled(
        name = "AshoraSkipNext",
        pathData = "M5.4,4.8L15,12L5.4,19.2z M16.4,4.8h2.4v14.4h-2.4z",
    )

    val Trash: ImageVector = filled(
        name = "AshoraTrash",
        pathData = "M9.4,2.8h5.2l1,2h4.4v2.2H4v-2.2h4.4z " +
            "M5.6,8.6h12.8l-1.1,12.6H6.7z",
    )

    private fun pathNodes(pathData: String) = PathParser().parsePathString(pathData).toNodes()

    private fun filled(name: String, pathData: String): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            addPath(
                pathData = pathNodes(pathData),
                fill = SolidColor(Color.White),
            )
        }.build()

    private fun stroked(name: String, pathData: String): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            addPath(
                pathData = pathNodes(pathData),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }.build()
}
