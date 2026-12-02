package com.timer.ashora.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Warm, cosy palette: cream, beige, peach, caramel, sage and silver-grey.
val Cream = Color(0xFFFBF3E8)
val Parchment = Color(0xFFFFF9F1)
val Sand = Color(0xFFF3E7D7)
val Caramel = Color(0xFFA9744F)
val CaramelLight = Color(0xFFE0AB84)
val CaramelDeep = Color(0xFF7A4E31)
val Sage = Color(0xFF7C9177)
val SageLight = Color(0xFFA9BFA2)
val Peach = Color(0xFFD79A76)
val SilverGrey = Color(0xFFB9B6BC)
val InkBrown = Color(0xFF332B24)

val Charcoal = Color(0xFF1E1A18)
val CharcoalSurface = Color(0xFF26211E)
val Taupe = Color(0xFF332C27)
val WarmHighlight = Color(0xFFF2E7DA)
val TowelSand = Color(0xFF423A34)

// Scene palette used by Asher's pixel art.
val SceneSkyDay = Color(0xFFCFE3E8)
val SceneSkyNight = Color(0xFF2C3350)
val PawGold = Color(0xFFE0A94F)

data class AshoraExtras(
    val paw: Color,
    val success: Color,
    val priorityHigh: Color,
    val priorityMedium: Color,
    val priorityLow: Color,
    val chart: List<Color>,
    val softSurface: Color,
)

val LocalAshoraExtras = staticCompositionLocalOf {
    AshoraExtras(
        paw = PawGold,
        success = Sage,
        priorityHigh = Peach,
        priorityMedium = Color(0xFFD9A85C),
        priorityLow = Sage,
        chart = listOf(Caramel, Sage, Peach, SilverGrey),
        softSurface = Sand,
    )
}

fun ashoraExtras(dark: Boolean) = if (dark) {
    AshoraExtras(
        paw = Color(0xFFE8BE7B),
        success = SageLight,
        priorityHigh = Color(0xFFE8AE8C),
        priorityMedium = Color(0xFFE3C083),
        priorityLow = Color(0xFFB6CBAF),
        chart = listOf(CaramelLight, SageLight, Color(0xFFE8AE8C), Color(0xFF9C98A2)),
        softSurface = Taupe,
    )
} else {
    AshoraExtras(
        paw = PawGold,
        success = Sage,
        priorityHigh = Color(0xFFC9714F),
        priorityMedium = Color(0xFFC79A46),
        priorityLow = Sage,
        chart = listOf(Caramel, Sage, Peach, SilverGrey),
        softSurface = Sand,
    )
}
