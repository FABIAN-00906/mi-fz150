package com.fabian.mifz150.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fabian.mifz150.data.repository.GarageRepository
import com.fabian.mifz150.ui.garage.MotoForm
import com.fabian.mifz150.ui.garage.RiderForm
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingState(
    val step: Int = 0,
    val rider: RiderForm = RiderForm(),
    val moto: MotoForm = MotoForm(),
    val saving: Boolean = false,
) {
    val canContinue: Boolean
        get() = when (step) {
            STEP_RIDER -> rider.isValid
            STEP_MOTO -> moto.isValid && moto.odometerKm.isNotBlank()
            else -> true
        }

    companion object {
        const val STEP_WELCOME = 0
        const val STEP_RIDER = 1
        const val STEP_MOTO = 2
        const val STEP_NOTIFICATIONS = 3
        const val STEPS = 4
    }
}

class OnboardingViewModel(private val garage: GarageRepository) : ViewModel() {
    private val _state = MutableStateFlow(OnboardingState())
    val state: StateFlow<OnboardingState> = _state.asStateFlow()

    fun updateRider(form: RiderForm) = _state.update { it.copy(rider = form) }
    fun updateMoto(form: MotoForm) = _state.update { it.copy(moto = form) }

    fun next() = _state.update {
        if (it.canContinue) it.copy(step = (it.step + 1).coerceAtMost(OnboardingState.STEPS - 1)) else it
    }

    fun back() = _state.update { it.copy(step = (it.step - 1).coerceAtLeast(0)) }

    /** Guarda todo. Al terminar, la app pasa sola a la pantalla principal. */
    fun finish() {
        val current = _state.value
        if (current.saving || !current.rider.isValid || !current.moto.isValid) return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            garage.completeOnboarding(current.rider.toEntity(), current.moto.toEntity())
        }
    }
}
