package com.fabian.mifz150

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.fabian.mifz150.data.repository.AppSettings
import com.fabian.mifz150.data.repository.GarageRepository
import com.fabian.mifz150.data.repository.SettingsRepository
import com.fabian.mifz150.data.repository.ThemeMode
import com.fabian.mifz150.ui.LocalAppContainer
import com.fabian.mifz150.ui.appViewModel
import com.fabian.mifz150.ui.navigation.MiFzNavigation
import com.fabian.mifz150.ui.onboarding.OnboardingScreen
import com.fabian.mifz150.ui.theme.MiFzTheme
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** Decide si mostrar la bienvenida o la app, y con qué tema. `null` = todavía cargando. */
class RootViewModel(garage: GarageRepository, settings: SettingsRepository) : ViewModel() {
    val isSetUp: StateFlow<Boolean?> = garage.isSetUp.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val settings: StateFlow<AppSettings?> = settings.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        val container = (application as MiFzApp).container

        setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                val root = appViewModel { c, _ -> RootViewModel(c.garage, c.settings) }
                val isSetUp by root.isSetUp.collectAsStateWithLifecycle()
                val settings by root.settings.collectAsStateWithLifecycle()
                splash.setKeepOnScreenCondition { root.isSetUp.value == null || root.settings.value == null }

                val dark = when (settings?.themeMode ?: ThemeMode.SYSTEM) {
                    ThemeMode.SYSTEM -> isSystemInDarkTheme()
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                }
                DisposableEffect(dark) {
                    val style = if (dark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    }
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                    onDispose {}
                }

                MiFzTheme(darkTheme = dark) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        Crossfade(targetState = isSetUp, label = "root") { ready ->
                            when (ready) {
                                true -> MiFzNavigation()
                                false -> OnboardingScreen()
                                null -> Unit
                            }
                        }
                    }
                }
            }
        }
    }
}
