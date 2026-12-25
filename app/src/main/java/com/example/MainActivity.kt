package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.StillPomodoroScreen
import com.example.ui.StillPomodoroViewModel
import com.example.ui.splash.StillSplashScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ZenThemePreset

class MainActivity : ComponentActivity() {
    private val viewModel: StillPomodoroViewModel by viewModels()
    private lateinit var notificationCoordinator: com.example.notifications.NotificationCoordinator

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        notificationCoordinator = com.example.notifications.NotificationCoordinator.getInstance(this)
        notificationCoordinator.syncReminderSchedule()

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val currentPreset = ZenThemePreset.fromId(settings.themePreset)
            var showSplash by remember { mutableStateOf(true) }

            MyApplicationTheme(themePreset = currentPreset) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Crossfade(
                        targetState = showSplash,
                        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
                        label = "splashCrossfade"
                    ) { isSplash ->
                        if (isSplash) {
                            StillSplashScreen(
                                preset = currentPreset,
                                onSplashFinished = { showSplash = false }
                            )
                        } else {
                            StillPomodoroScreen(viewModel = viewModel)
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::notificationCoordinator.isInitialized) {
            notificationCoordinator.isAppInForeground = true
        }
        viewModel.onAppResumed()
    }

    override fun onPause() {
        super.onPause()
        if (::notificationCoordinator.isInitialized) {
            notificationCoordinator.isAppInForeground = false
        }
    }
}


