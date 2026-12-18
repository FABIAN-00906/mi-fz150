package com.fabian.mifz150.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.fabian.mifz150.AppContainer

val LocalAppContainer = staticCompositionLocalOf<AppContainer> { error("AppContainer no está disponible") }

/** Crea un ViewModel con acceso a las dependencias de la app y a los argumentos de navegación. */
@Composable
inline fun <reified VM : ViewModel> appViewModel(
    crossinline create: (container: AppContainer, handle: SavedStateHandle) -> VM,
): VM {
    val container = LocalAppContainer.current
    return viewModel(factory = viewModelFactory { initializer { create(container, createSavedStateHandle()) } })
}
