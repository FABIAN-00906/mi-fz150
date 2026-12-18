package com.fabian.mifz150.ui.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fabian.mifz150.ui.appViewModel
import com.fabian.mifz150.ui.components.AnimatedProgressBar
import com.fabian.mifz150.ui.garage.MotoBasicFields
import com.fabian.mifz150.ui.garage.RiderFields
import com.fabian.mifz150.ui.moto.InteractiveMoto
import com.fabian.mifz150.ui.theme.MiFzTheme

@Composable
fun OnboardingScreen() {
    val vm = appViewModel { c, _ -> OnboardingViewModel(c.garage) }
    val state by vm.state.collectAsStateWithLifecycle()
    BackHandler(enabled = state.step > 0) { vm.back() }

    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(MiFzTheme.moto.heroGradient))
            .systemBarsPadding()
            .imePadding(),
    ) {
        if (state.step > 0) {
            AnimatedProgressBar(
                progress = state.step / (OnboardingState.STEPS - 1f),
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
            )
        }
        AnimatedContent(
            targetState = state.step,
            transitionSpec = {
                val forward = targetState > initialState
                (slideInHorizontally(tween(380)) { if (forward) it else -it } + fadeIn()) togetherWith
                    (slideOutHorizontally(tween(380)) { if (forward) -it / 3 else it / 3 } + fadeOut())
            },
            label = "onboarding",
            modifier = Modifier.weight(1f),
        ) { step ->
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                when (step) {
                    OnboardingState.STEP_WELCOME -> WelcomeStep()
                    OnboardingState.STEP_RIDER -> {
                        StepHeader("¿Quién eres?", "Así sé a quién saludar y tengo tus datos a mano si algo pasa en la vía.")
                        RiderFields(state.rider, vm::updateRider, showEmergency = false)
                    }
                    OnboardingState.STEP_MOTO -> {
                        StepHeader("Tu FZ", "Los datos básicos. Los de la tarjeta de propiedad los puedes llenar luego en Garaje.")
                        MotoBasicFields(state.moto, vm::updateMoto)
                    }
                    else -> NotificationsStep(name = state.rider.nickname.ifBlank { state.rider.name.substringBefore(' ') })
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.step > 0) {
                OutlinedButton(onClick = vm::back, modifier = Modifier.height(54.dp)) { Text("Atrás") }
            }
            val last = state.step == OnboardingState.STEPS - 1
            Button(
                onClick = if (last) vm::finish else vm::next,
                enabled = state.canContinue && !state.saving,
                modifier = Modifier.weight(1f).height(54.dp),
            ) {
                Text(
                    when {
                        state.step == 0 -> "Arranquemos"
                        last -> "Entrar a mi garaje"
                        else -> "Siguiente"
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Composable
private fun StepHeader(title: String, subtitle: String) {
    Spacer(Modifier.height(8.dp))
    Text(title, style = MaterialTheme.typography.displaySmall)
    Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(4.dp))
}

@Composable
private fun WelcomeStep() {
    Spacer(Modifier.height(24.dp))
    Text(
        "MI FZ",
        style = MaterialTheme.typography.displaySmall,
        color = MaterialTheme.colorScheme.secondary,
    )
    Text("Todo lo de tu moto, en un solo lugar.", style = MaterialTheme.typography.headlineMedium)
    InteractiveMoto(
        selected = null,
        partStates = emptyMap(),
        onSelect = {},
        modifier = Modifier.fillMaxWidth().aspectRatio(1.6f),
    )
    Text(
        "Hecha a la medida de tu Yamaha FZ 150 2.0 modelo 2020: mantenimientos, cambios de aceite, " +
            "cadena, batería, lo que le compras, lo que le falta y los papeles al día.",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun NotificationsStep(name: String) {
    var requested by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { requested = true }
    Spacer(Modifier.height(24.dp))
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(96.dp).background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f), MaterialTheme.shapes.extraLarge),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.NotificationsActive, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(52.dp))
        }
    }
    Text(
        if (name.isBlank()) "¡Listo!" else "¡Listo, $name!",
        style = MaterialTheme.typography.displaySmall,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    Text(
        "Te aviso cuando toque el aceite, la cadena o la revisión, cuando se te vaya a vencer el SOAT, " +
            "la tecnomecánica o la licencia, y cada semana te pregunto el kilometraje para avisarte a tiempo.",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        FilledTonalButton(
            onClick = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) },
            enabled = !requested,
            modifier = Modifier.fillMaxWidth().height(54.dp),
        ) { Text(if (requested) "Permiso solicitado" else "Activar avisos") }
    }
}
