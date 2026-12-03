package com.timer.ashora.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.timer.ashora.data.model.AsherActivity
import com.timer.ashora.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import kotlin.math.max

private val Context.ashoraDataStore: DataStore<Preferences> by preferencesDataStore(name = "ashora_prefs")

/** Study, reading and work switch Do Not Disturb on unless the user picks others. */
val DefaultDndActivities: Set<String> = setOf(
    AsherActivity.STUDY.key,
    AsherActivity.READING.key,
    AsherActivity.WORK.key,
)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val sessionsBeforeLongBreak: Int = 4,
    val autoStartBreaks: Boolean = false,
    val autoStartFocus: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val soundVolume: Int = 70,
    val completionSound: String = "gentle_bell",
    val breakSound: String = "magic_chime",
    val repeatSoundUntilDismissed: Boolean = true,
    val dndEnabled: Boolean = false,
    val dndOnlySelectedActivities: Boolean = true,
    val dndActivities: Set<String> = DefaultDndActivities,
    val dndRestoreAfterSession: Boolean = true,
    val dailyGoalMinutes: Int = 60,
    val userName: String = "",
    val pawPoints: Long = 0L,
    val lifetimePoints: Long = 0L,
    val unlockedItems: Set<String> = emptySet(),
    val unlockedAchievements: Set<String> = emptySet(),
    val equippedAccessory: String? = null,
    val roomTheme: String = "cream",
    val accentColor: Int = 0,
    val equippedToy: String? = null,
    val petCount: Int = 0,
    val feedCount: Int = 0,
    val lastInteractionAt: Long = 0L,
) {
    val greetingName: String get() = userName.trim().ifBlank { "friend" }
}

/** True when a focus session on this activity should switch Do Not Disturb on. */
fun AppSettings.dndAppliesTo(activity: AsherActivity): Boolean =
    dndEnabled && (if (dndOnlySelectedActivities) activity.key in dndActivities else true)

private object Keys {
    val THEME = stringPreferencesKey("theme_mode")
    val FOCUS_MINUTES = intPreferencesKey("focus_minutes")
    val SHORT_BREAK = intPreferencesKey("short_break")
    val LONG_BREAK = intPreferencesKey("long_break")
    val SESSIONS_BEFORE_LONG = intPreferencesKey("sessions_before_long")
    val AUTO_BREAK = booleanPreferencesKey("auto_break")
    val AUTO_FOCUS = booleanPreferencesKey("auto_focus")
    val NOTIFICATIONS = booleanPreferencesKey("notifications")
    val SOUND = booleanPreferencesKey("sound")
    val HAPTICS = booleanPreferencesKey("haptics")
    val SOUND_VOLUME = intPreferencesKey("sound_volume")
    val COMPLETION_SOUND = stringPreferencesKey("completion_sound")
    val BREAK_SOUND = stringPreferencesKey("break_sound")
    val REPEAT_SOUND = booleanPreferencesKey("repeat_sound")
    val DND_ENABLED = booleanPreferencesKey("dnd_enabled")
    val DND_ONLY_SELECTED = booleanPreferencesKey("dnd_only_selected")
    val DND_ACTIVITIES = stringSetPreferencesKey("dnd_activities")
    val DND_RESTORE = booleanPreferencesKey("dnd_restore")
    val DAILY_GOAL = intPreferencesKey("daily_goal")
    val USER_NAME = stringPreferencesKey("user_name")
    val PAW_POINTS = longPreferencesKey("paw_points")
    val LIFETIME_POINTS = longPreferencesKey("lifetime_points")
    val UNLOCKED = stringSetPreferencesKey("unlocked_items")
    val ACHIEVEMENTS = stringSetPreferencesKey("achievements")
    val ACCESSORY = stringPreferencesKey("equipped_accessory")
    val ROOM_THEME = stringPreferencesKey("room_theme")
    val ACCENT = intPreferencesKey("accent_color")
    val TOY = stringPreferencesKey("equipped_toy")
    val PET_COUNT = intPreferencesKey("pet_count")
    val FEED_COUNT = intPreferencesKey("feed_count")
    val LAST_INTERACTION = longPreferencesKey("last_interaction")
}

private fun Preferences.toSettings(): AppSettings = AppSettings(
    themeMode = runCatching { ThemeMode.valueOf(this[Keys.THEME] ?: "") }.getOrDefault(ThemeMode.SYSTEM),
    focusMinutes = this[Keys.FOCUS_MINUTES] ?: 25,
    shortBreakMinutes = this[Keys.SHORT_BREAK] ?: 5,
    longBreakMinutes = this[Keys.LONG_BREAK] ?: 15,
    sessionsBeforeLongBreak = this[Keys.SESSIONS_BEFORE_LONG] ?: 4,
    autoStartBreaks = this[Keys.AUTO_BREAK] ?: false,
    autoStartFocus = this[Keys.AUTO_FOCUS] ?: false,
    notificationsEnabled = this[Keys.NOTIFICATIONS] ?: true,
    soundEnabled = this[Keys.SOUND] ?: true,
    hapticsEnabled = this[Keys.HAPTICS] ?: true,
    soundVolume = this[Keys.SOUND_VOLUME] ?: 70,
    completionSound = this[Keys.COMPLETION_SOUND] ?: "gentle_bell",
    breakSound = this[Keys.BREAK_SOUND] ?: "magic_chime",
    repeatSoundUntilDismissed = this[Keys.REPEAT_SOUND] ?: true,
    dndEnabled = this[Keys.DND_ENABLED] ?: false,
    dndOnlySelectedActivities = this[Keys.DND_ONLY_SELECTED] ?: true,
    dndActivities = this[Keys.DND_ACTIVITIES] ?: DefaultDndActivities,
    dndRestoreAfterSession = this[Keys.DND_RESTORE] ?: true,
    dailyGoalMinutes = this[Keys.DAILY_GOAL] ?: 60,
    userName = this[Keys.USER_NAME] ?: "",
    pawPoints = this[Keys.PAW_POINTS] ?: 0L,
    lifetimePoints = this[Keys.LIFETIME_POINTS] ?: 0L,
    unlockedItems = this[Keys.UNLOCKED] ?: emptySet(),
    unlockedAchievements = this[Keys.ACHIEVEMENTS] ?: emptySet(),
    equippedAccessory = this[Keys.ACCESSORY],
    roomTheme = this[Keys.ROOM_THEME] ?: "cream",
    accentColor = this[Keys.ACCENT] ?: 0,
    equippedToy = this[Keys.TOY],
    petCount = this[Keys.PET_COUNT] ?: 0,
    feedCount = this[Keys.FEED_COUNT] ?: 0,
    lastInteractionAt = this[Keys.LAST_INTERACTION] ?: 0L,
)

private fun androidx.datastore.preferences.core.MutablePreferences.write(settings: AppSettings) {
    this[Keys.THEME] = settings.themeMode.name
    this[Keys.FOCUS_MINUTES] = settings.focusMinutes
    this[Keys.SHORT_BREAK] = settings.shortBreakMinutes
    this[Keys.LONG_BREAK] = settings.longBreakMinutes
    this[Keys.SESSIONS_BEFORE_LONG] = settings.sessionsBeforeLongBreak
    this[Keys.AUTO_BREAK] = settings.autoStartBreaks
    this[Keys.AUTO_FOCUS] = settings.autoStartFocus
    this[Keys.NOTIFICATIONS] = settings.notificationsEnabled
    this[Keys.SOUND] = settings.soundEnabled
    this[Keys.HAPTICS] = settings.hapticsEnabled
    this[Keys.SOUND_VOLUME] = settings.soundVolume
    this[Keys.COMPLETION_SOUND] = settings.completionSound
    this[Keys.BREAK_SOUND] = settings.breakSound
    this[Keys.REPEAT_SOUND] = settings.repeatSoundUntilDismissed
    this[Keys.DND_ENABLED] = settings.dndEnabled
    this[Keys.DND_ONLY_SELECTED] = settings.dndOnlySelectedActivities
    this[Keys.DND_ACTIVITIES] = settings.dndActivities
    this[Keys.DND_RESTORE] = settings.dndRestoreAfterSession
    this[Keys.DAILY_GOAL] = settings.dailyGoalMinutes
    this[Keys.USER_NAME] = settings.userName
    this[Keys.PAW_POINTS] = settings.pawPoints
    this[Keys.LIFETIME_POINTS] = settings.lifetimePoints
    this[Keys.UNLOCKED] = settings.unlockedItems
    this[Keys.ACHIEVEMENTS] = settings.unlockedAchievements
    val accessory = settings.equippedAccessory
    if (accessory != null) {
        this[Keys.ACCESSORY] = accessory
    } else {
        remove(Keys.ACCESSORY)
    }
    this[Keys.ROOM_THEME] = settings.roomTheme
    this[Keys.ACCENT] = settings.accentColor
    val toy = settings.equippedToy
    if (toy != null) {
        this[Keys.TOY] = toy
    } else {
        remove(Keys.TOY)
    }
    this[Keys.PET_COUNT] = settings.petCount
    this[Keys.FEED_COUNT] = settings.feedCount
    this[Keys.LAST_INTERACTION] = settings.lastInteractionAt
}

class SettingsRepository(context: Context) {

    private val dataStore = context.applicationContext.ashoraDataStore

    val settings: Flow<AppSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { it.toSettings() }

    suspend fun current(): AppSettings = settings.first()

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        dataStore.edit { prefs ->
            val next = transform(prefs.toSettings())
            prefs.write(next)
        }
    }

    suspend fun addPoints(points: Long) {
        if (points == 0L) return
        update { settings ->
            settings.copy(
                pawPoints = (settings.pawPoints + points).coerceAtLeast(0L),
                lifetimePoints = settings.lifetimePoints + max(0L, points),
            )
        }
    }

    /** Returns true when the purchase went through. */
    suspend fun purchase(itemId: String, cost: Int): Boolean {
        var success = false
        update { settings ->
            when {
                settings.unlockedItems.contains(itemId) -> {
                    success = true
                    settings
                }
                settings.pawPoints >= cost -> {
                    success = true
                    settings.copy(
                        pawPoints = settings.pawPoints - cost,
                        unlockedItems = settings.unlockedItems + itemId,
                    )
                }
                else -> settings
            }
        }
        return success
    }

    suspend fun equipAccessory(itemId: String?) = update { it.copy(equippedAccessory = itemId) }

    suspend fun equipToy(itemId: String?) = update { it.copy(equippedToy = itemId) }

    suspend fun setRoomTheme(themeId: String) = update { it.copy(roomTheme = themeId) }

    suspend fun setAccentColor(argb: Int) = update { it.copy(accentColor = argb) }

    suspend fun setCompletionSound(key: String) = update { it.copy(completionSound = key) }

    suspend fun setBreakSound(key: String) = update { it.copy(breakSound = key) }

    suspend fun setSoundVolume(percent: Int) =
        update { it.copy(soundVolume = percent.coerceIn(0, 100)) }

    suspend fun setRepeatSound(enabled: Boolean) =
        update { it.copy(repeatSoundUntilDismissed = enabled) }

    suspend fun setDndEnabled(enabled: Boolean) = update { it.copy(dndEnabled = enabled) }

    suspend fun setDndOnlySelected(enabled: Boolean) =
        update { it.copy(dndOnlySelectedActivities = enabled) }

    suspend fun setDndRestore(enabled: Boolean) =
        update { it.copy(dndRestoreAfterSession = enabled) }

    suspend fun setDndActivity(activity: AsherActivity) = update {
        val chosen = it.dndActivities
        it.copy(
            dndActivities = if (activity.key in chosen) {
                chosen - activity.key
            } else {
                chosen + activity.key
            },
        )
    }

    suspend fun unlockAchievements(ids: Set<String>) {
        if (ids.isEmpty()) return
        update { it.copy(unlockedAchievements = it.unlockedAchievements + ids) }
    }

    suspend fun registerPetting(): Int {
        var count = 0
        update { settings ->
            count = settings.petCount + 1
            settings.copy(petCount = count, lastInteractionAt = System.currentTimeMillis())
        }
        return count
    }

    suspend fun registerFeeding() = update {
        it.copy(feedCount = it.feedCount + 1, lastInteractionAt = System.currentTimeMillis())
    }
}
