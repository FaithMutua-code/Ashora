package com.timer.ashora.ui.asher

import androidx.compose.ui.graphics.ImageBitmap
import com.timer.ashora.data.model.AsherActivity
import com.timer.ashora.data.model.AsherMood
import com.timer.ashora.data.model.RoomTheme

/**
 * Renders Asher's scenes once and keeps them, so the timer screen never re-rasterises
 * the same frame while a session is running.
 */
private val sceneCache = object : LinkedHashMap<String, ImageBitmap>(12, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>): Boolean =
        size > 64
}

fun asherSceneBitmap(
    activity: AsherActivity,
    dark: Boolean,
    theme: RoomTheme,
    tailFrame: Int,
    blink: Boolean,
    accessory: String?,
    mood: AsherMood,
    toy: String? = null,
): ImageBitmap {
    val key = "$activity-${theme.id}-$dark-$tailFrame-$blink-$accessory-${mood.name}-$toy"
    sceneCache[key]?.let { return it }
    return AsherArt.render(
        activity = activity,
        dark = dark,
        theme = theme,
        tailFrame = tailFrame,
        blink = blink,
        accessory = accessory,
        mood = mood,
        toy = toy,
    ).toImageBitmap().also { sceneCache[key] = it }
}
