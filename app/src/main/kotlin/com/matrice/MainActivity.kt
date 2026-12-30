package com.matrice

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.matrice.ui.MatriceApp
import com.matrice.ui.settings.SettingsViewModel
import com.matrice.ui.theme.MatriceTheme
import com.matrice.ui.theme.isDarkTheme
import org.koin.androidx.compose.koinViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val state by koinViewModel<SettingsViewModel>().state.collectAsStateWithLifecycle()
            // Nothing is drawn for the moment it takes to load, so that the wrong theme never flashes up
            val settings = state.settings ?: return@setContent

            // The icons in the system bars must fit the app's theme, which can differ from the system's
            val dark = isDarkTheme(settings.theme)
            LaunchedEffect(dark) {
                val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }

            val view = LocalView.current
            DisposableEffect(view, settings.keepScreenOn) {
                view.keepScreenOn = settings.keepScreenOn
                onDispose { view.keepScreenOn = false }
            }

            MatriceTheme(mode = settings.theme, pureBlack = settings.pureBlack) {
                MatriceApp(settings)
            }
        }
    }
}
