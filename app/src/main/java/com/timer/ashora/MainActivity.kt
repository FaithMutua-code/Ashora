package com.timer.ashora

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.timer.ashora.data.prefs.AppSettings
import com.timer.ashora.notifications.Notifications
import com.timer.ashora.ui.navigation.AshoraApp
import com.timer.ashora.ui.theme.AshoraTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        Notifications.ensureChannels(this)

        val container = (application as AshoraApplication).container

        setContent {
            val settings by container.settingsRepository.settings.collectAsStateWithLifecycle(
                initialValue = AppSettings(),
            )
            AshoraTheme(
                themeMode = settings.themeMode,
                accent = settings.accentColor,
            ) {
                AshoraApp(container = container)
            }
        }
    }
}
