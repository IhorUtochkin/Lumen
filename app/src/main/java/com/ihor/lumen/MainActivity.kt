package com.ihor.lumen

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.ihor.lumen.ui.AppViewModelProvider
import com.ihor.lumen.ui.LumenApp
import com.ihor.lumen.ui.MainViewModel
import com.ihor.lumen.ui.onboarding.OnboardingScreen
import com.ihor.lumen.ui.theme.LumenTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels { AppViewModelProvider.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Count steps only while the app is on screen. repeatOnLifecycle(STARTED) cancels this when
        // the app goes to the background, so the step sensor isn't left running.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.trackSteps()
            }
        }
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            // System / Light / Dark / Adaptive. Adaptive goes dark when the light sensor says the room is dark
            val darkTheme = state.themeMode.isDark(
                systemDark = isSystemInDarkTheme(),
                lowLight = state.lowLight
            )
            // Redo edge-to-edge when the theme flips, so the status bar icons stay readable (dark on light, light on dark)
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM) { darkTheme }
                )
                onDispose {}
            }
            LumenTheme(darkTheme = darkTheme) {
                // Wait until DataStore has loaded, otherwise onboarding would flash up for a split second on every launch.
                // Onboarding isn't a nav destination on purpose: once it's done you can't press Back into it.
                if (!state.isLoading) {
                    Crossfade(targetState = state.onboardingDone, label = "onboarding") { onboardingDone ->
                        if (onboardingDone) LumenApp() else OnboardingScreen()
                    }
                }
            }
        }
    }

    // The user might have allowed the activity permission in the phone's Settings, so check again when we come back
    override fun onResume() {
        super.onResume()
        viewModel.refreshStepPermission()
    }

    private companion object {
        val LIGHT_SCRIM = Color.argb(0xE6, 0xFF, 0xFF, 0xFF)
        val DARK_SCRIM = Color.argb(0x80, 0x1B, 0x1B, 0x1B)
    }
}
