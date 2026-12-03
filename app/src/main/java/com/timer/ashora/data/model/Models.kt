package com.timer.ashora.data.model

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.max

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Every activity Asher can do with the user. */
enum class AsherActivity(
    val key: String,
    val label: String,
    val emoji: String,
    val blurb: String,
) {
    STUDY("study", "Study", "\uD83D\uDCDA", "Asher curls up with his books"),
    WORK("work", "Work", "\uD83D\uDCBB", "Asher types away at his little laptop"),
    READING("reading", "Reading", "\uD83D\uDCD6", "Asher settles in with a story"),
    COOKING("cooking", "Cooking", "\uD83C\uDF73", "Asher puts on his tiny chef hat"),
    CLEANING("cleaning", "Cleaning", "\uD83E\uDDF9", "Asher sweeps along with you"),
    EXERCISE("exercise", "Exercise", "\uD83C\uDFCB\uFE0F", "Asher stretches beside you"),
    REST("rest", "Rest", "\uD83C\uDF19", "Asher naps on his soft cushion"),
    PERSONAL("personal", "Personal", "\u2615", "Asher potters around the room"),
    CUSTOM("custom", "Custom", "\uD83D\uDC3E", "Asher keeps you company");

    companion object {
        fun fromKey(key: String?): AsherActivity =
            entries.firstOrNull { it.key == key } ?: CUSTOM
    }
}

enum class Priority(val key: String, val label: String) {
    LOW("low", "Low"),
    MEDIUM("medium", "Medium"),
    HIGH("high", "High");

    companion object {
        fun fromKey(key: String?): Priority =
            entries.firstOrNull { it.key == key } ?: MEDIUM
    }
}

enum class AsherMood(val label: String, val message: String) {
    HAPPY("Happy", "Asher is purring beside you."),
    SLEEPY("Sleepy", "Asher yawns and blinks slowly."),
    CURIOUS("Curious", "Asher tilts his head at you."),
    EXCITED("Excited", "Asher's tail is swishing happily!"),
    RELAXED("Relaxed", "Asher stretches out, perfectly content."),
}

data class Task(
    val id: Long = 0L,
    val title: String = "",
    val description: String = "",
    val activity: AsherActivity = AsherActivity.PERSONAL,
    val customCategory: String = "",
    val dueDate: LocalDate? = null,
    val dueTime: LocalTime? = null,
    val estimatedMinutes: Int = 25,
    val priority: Priority = Priority.MEDIUM,
    val reminderAt: Long? = null,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val categoryLabel: String
        get() = if (activity == AsherActivity.CUSTOM && customCategory.isNotBlank()) {
            customCategory.trim()
        } else {
            activity.label
        }

    fun isOverdue(now: LocalDateTime = LocalDateTime.now()): Boolean {
        if (isCompleted) return false
        val date = dueDate ?: return false
        val time = dueTime ?: LocalTime.MAX
        return LocalDateTime.of(date, time).isBefore(now)
    }

    fun dueLabel(now: LocalDate = LocalDate.now()): String {
        val date = dueDate ?: return "No due date"
        val day = when (date) {
            now -> "Today"
            now.plusDays(1) -> "Tomorrow"
            now.minusDays(1) -> "Yesterday"
            else -> date.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
        }
        val time = dueTime?.format(DateTimeFormatter.ofPattern("h:mm a")) ?: return day
        return "$day \u00B7 $time"
    }
}

data class FocusSession(
    val id: Long = 0L,
    val activity: AsherActivity = AsherActivity.STUDY,
    val startedAt: Long = 0L,
    val endedAt: Long = 0L,
    val minutes: Int = 0,
    val points: Int = 0,
    val completed: Boolean = true,
    val taskId: Long? = null,
    val taskTitle: String = "",
)

data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val emoji: String,
)

val AshoraAchievements: List<Achievement> = listOf(
    Achievement("first_session", "First Paw", "Finish your very first focus session.", "\uD83D\uDC3E"),
    Achievement("sessions_10", "Steady Paws", "Finish 10 focus sessions.", "\uD83D\uDC31"),
    Achievement("sessions_50", "Focus Companion", "Finish 50 focus sessions.", "\uD83C\uDF1F"),
    Achievement("hour_1", "One Quiet Hour", "Focus for a full hour in total.", "\u23F3"),
    Achievement("hours_10", "Ten Cozy Hours", "Focus for 10 hours in total.", "\uD83D\uDD6F\uFE0F"),
    Achievement("tasks_5", "Helping Hand", "Complete 5 tasks.", "\u2705"),
    Achievement("tasks_25", "Tidy Together", "Complete 25 tasks.", "\uD83E\uDDF9"),
    Achievement("streak_3", "Three Nice Days", "Focus on 3 days in a row.", "\uD83C\uDF31"),
    Achievement("streak_7", "A Warm Week", "Focus on 7 days in a row.", "\uD83C\uDF3E"),
    Achievement("points_250", "Paw Points Pile", "Earn 250 paw points.", "\uD83E\uDE99"),
    Achievement("early_bird", "Early Bird", "Start a focus session before 8 am.", "\uD83C\uDF05"),
    Achievement("night_owl", "Quiet Night", "Start a focus session after 10 pm.", "\uD83C\uDF19"),
)

enum class ShopKind(val label: String) {
    ACCESSORY("Accessories"),
    TOY("Toys"),
    FURNITURE("Furniture"),
    WALLPAPER("Wallpapers"),
}

data class ShopItem(
    val id: String,
    val name: String,
    val kind: ShopKind,
    val cost: Int,
    val emoji: String,
    val description: String,
)

val AshoraShop: List<ShopItem> = listOf(
    ShopItem("bowtie", "Caramel Bow Tie", ShopKind.ACCESSORY, 40, "\uD83C\uDF80", "A tiny bow tie for special focus days."),
    ShopItem("scarf", "Sage Scarf", ShopKind.ACCESSORY, 70, "\uD83E\uDDE3", "Soft sage wool, knitted just for Asher."),
    ShopItem("flower", "Daisy Crown", ShopKind.ACCESSORY, 110, "\uD83C\uDF3C", "A little flower crown from the garden."),
    ShopItem("beanie", "Cozy Beanie", ShopKind.ACCESSORY, 150, "\uD83E\uDDE2", "For chilly early-morning sessions."),
    ShopItem("yarn", "Yarn Ball", ShopKind.TOY, 30, "\uD83E\uDDF6", "Endless entertainment, slightly tangled."),
    ShopItem("mouse", "Felt Mouse", ShopKind.TOY, 60, "\uD83D\uDC01", "Asher's favourite little toy."),
    ShopItem("feather", "Feather Wand", ShopKind.TOY, 90, "\uD83E\uDEB6", "A bouncy feather for pouncing practice."),
    ShopItem("box", "Cardboard Box", ShopKind.TOY, 80, "\uD83D\uDCE6", "If it fits, Asher sits."),
    ShopItem("fish", "Wiggly Fish", ShopKind.TOY, 120, "\uD83D\uDC1F", "It wiggles. Asher is fascinated."),
    ShopItem("cushion", "Cloud Cushion", ShopKind.FURNITURE, 90, "\u2601\uFE0F", "An extra fluffy nap spot."),
    ShopItem("cat_tree", "Little Cat Tree", ShopKind.FURNITURE, 160, "\uD83C\uDF33", "Three levels of cozy supervision."),
    ShopItem("bookshelf", "Tiny Bookshelf", ShopKind.FURNITURE, 200, "\uD83D\uDCDA", "For a well-read cat."),
    ShopItem("theme_sage", "Sage Morning Wallpaper", ShopKind.WALLPAPER, 80, "\uD83C\uDF3F", "Soft sage walls with warm light."),
    ShopItem("theme_sunset", "Peach Sunset Wallpaper", ShopKind.WALLPAPER, 120, "\uD83C\uDF05", "Golden hour, all day long."),
    ShopItem("theme_night", "Starry Night Wallpaper", ShopKind.WALLPAPER, 160, "\uD83C\uDF1C", "A quiet night sky for late sessions."),
)

enum class RoomTheme(
    val id: String,
    val label: String,
    val cost: Int,
    val wallLight: Long,
    val wallDark: Long,
    val accentLight: Long,
    val accentDark: Long,
) {
    CREAM("cream", "Warm Cream", 0, 0xFFF3E3CE, 0xFF3A3029, 0xFFD8BFA0, 0xFF4E4136),
    SAGE("sage", "Sage Morning", 80, 0xFFE2E9D8, 0xFF2F3830, 0xFFA8BC9C, 0xFF425143),
    SUNSET("sunset", "Peach Sunset", 120, 0xFFF9DFCB, 0xFF3B2B26, 0xFFE7A982, 0xFF574136),
    NIGHT("night", "Starry Night", 160, 0xFFD9DAE8, 0xFF232838, 0xFF9096BC, 0xFF38405C);

    companion object {
        fun fromId(id: String?): RoomTheme = entries.firstOrNull { it.id == id } ?: CREAM
    }
}

fun pawPointsFor(minutes: Int): Int = when {
    minutes >= 60 -> 50
    minutes >= 45 -> 35
    minutes >= 25 -> 20
    minutes >= 15 -> 10
    else -> max(3, minutes / 3)
}

fun formatMinutes(totalMinutes: Int): String {
    if (totalMinutes <= 0) return "0m"
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours == 0 -> "${minutes}m"
        minutes == 0 -> "${hours}h"
        else -> "${hours}h ${minutes}m"
    }
}

fun formatClock(seconds: Int): String {
    val safe = max(0, seconds)
    return "%02d:%02d".format(safe / 60, safe % 60)
}

/** Shows hours once a session runs past an hour: 1:25:30 instead of 85:30. */
fun formatClockLong(seconds: Int): String {
    val safe = max(0, seconds)
    val hours = safe / 3600
    val minutes = (safe % 3600) / 60
    val secs = safe % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, secs)
    } else {
        "%02d:%02d".format(minutes, secs)
    }
}

/** Human label for a chosen duration, e.g. "25m" or "1h 25m 30s". */
fun durationLabel(seconds: Int): String {
    val safe = max(0, seconds)
    val hours = safe / 3600
    val minutes = (safe % 3600) / 60
    val secs = safe % 60
    val parts = buildList {
        if (hours > 0) add("${hours}h")
        if (minutes > 0) add("${minutes}m")
        if (secs > 0 || isEmpty()) add("${secs}s")
    }
    return parts.joinToString(" ")
}
