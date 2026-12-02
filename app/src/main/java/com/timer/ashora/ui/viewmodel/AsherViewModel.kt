package com.timer.ashora.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.timer.ashora.AppContainer
import com.timer.ashora.data.model.AsherMood
import com.timer.ashora.data.model.AshoraShop
import com.timer.ashora.data.model.ProgressStats
import com.timer.ashora.data.model.RoomTheme
import com.timer.ashora.data.model.ShopItem
import com.timer.ashora.data.model.ShopKind
import com.timer.ashora.data.model.StatsCalculator
import com.timer.ashora.data.prefs.AppSettings
import com.timer.ashora.notifications.Feedback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDateTime

data class AsherUiState(
    val settings: AppSettings = AppSettings(),
    val stats: ProgressStats = ProgressStats(),
    val mood: AsherMood = AsherMood.HAPPY,
    val speech: String? = null,
) {
    val roomTheme: RoomTheme get() = RoomTheme.fromId(settings.roomTheme)
    val equippedAccessory: String? get() = settings.equippedAccessory
    val ownedItems: Set<String> get() = settings.unlockedItems
}

class AsherViewModel(private val container: AppContainer) : ViewModel() {

    private val speech = MutableStateFlow<String?>(null)

    val uiState: StateFlow<AsherUiState> = combine(
        container.settingsRepository.settings,
        container.sessionRepository.sessions,
        container.taskRepository.tasks,
        speech,
    ) { settings, sessions, tasks, message ->
        AsherUiState(
            settings = settings,
            stats = StatsCalculator.compute(sessions, tasks),
            mood = moodFor(settings),
            speech = message,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AsherUiState(),
    )

    val shop: List<ShopItem> = AshoraShop

    private fun moodFor(settings: AppSettings): AsherMood {
        val hour = LocalDateTime.now().hour
        val justInteracted = System.currentTimeMillis() - settings.lastInteractionAt < 4 * 60_000L
        return when {
            justInteracted -> AsherMood.EXCITED
            hour >= 22 || hour < 6 -> AsherMood.SLEEPY
            settings.petCount > 0 && settings.petCount % 5 == 0 -> AsherMood.CURIOUS
            settings.feedCount > 0 -> AsherMood.HAPPY
            else -> AsherMood.RELAXED
        }
    }

    fun pet() {
        viewModelScope.launch {
            val count = container.rewardRepository.pet()
            Feedback.tap(container.appContext, container.settingsRepository.current().hapticsEnabled)
            speak(
                when (count % 4) {
                    0 -> "Asher flops over for a belly rub."
                    1 -> "Purrrr. Asher leans into your hand."
                    2 -> "Asher's tail curls into a happy question mark."
                    else -> "Asher blinks slowly. That means he loves you."
                },
            )
        }
    }

    fun feed() {
        viewModelScope.launch {
            container.rewardRepository.feed()
            speak("Asher munches happily. Thank you!")
        }
    }

    fun play() {
        viewModelScope.launch {
            speak("You swish the toy. Asher pounces with great dignity.")
        }
    }

    fun purchase(item: ShopItem) {
        viewModelScope.launch {
            val success = container.rewardRepository.purchase(item)
            if (success) {
                when (item.kind) {
                    ShopKind.WALLPAPER -> {
                        val theme = when (item.id) {
                            "theme_sage" -> RoomTheme.SAGE
                            "theme_sunset" -> RoomTheme.SUNSET
                            "theme_night" -> RoomTheme.NIGHT
                            else -> RoomTheme.CREAM
                        }
                        container.rewardRepository.setRoomTheme(theme.id)
                    }
                    ShopKind.ACCESSORY -> container.rewardRepository.equipAccessory(item.id)
                    ShopKind.TOY -> container.rewardRepository.equipToy(item.id)
                    else -> Unit
                }
                speak("Unlocked ${item.name}!")
            } else {
                speak("Not enough paw points yet \u2014 ${item.cost - container.settingsRepository.current().pawPoints} to go.")
            }
        }
    }

    fun equipAccessory(itemId: String?) {
        viewModelScope.launch {
            container.rewardRepository.equipAccessory(itemId)
            speak(if (itemId == null) "Asher is back to his natural fluff." else "Looking lovely, Asher.")
        }
    }

    fun equipToy(itemId: String?) {
        viewModelScope.launch { container.rewardRepository.equipToy(itemId) }
    }

    fun setRoomTheme(theme: RoomTheme) {
        viewModelScope.launch {
            container.rewardRepository.setRoomTheme(theme.id)
            speak("The room feels cozier already.")
        }
    }

    private fun speak(message: String) {
        speech.value = message
    }

    fun clearSpeech() {
        speech.value = null
    }
}
