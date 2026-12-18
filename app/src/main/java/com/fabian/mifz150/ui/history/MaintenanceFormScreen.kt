package com.fabian.mifz150.ui.history

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Store
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fabian.mifz150.domain.MaintenanceType
import com.fabian.mifz150.ui.appViewModel
import com.fabian.mifz150.ui.components.AppTextField
import com.fabian.mifz150.ui.components.DateField
import com.fabian.mifz150.ui.components.DropdownField
import com.fabian.mifz150.ui.components.FormScaffold
import com.fabian.mifz150.ui.components.MoneyField
import com.fabian.mifz150.ui.components.NumberField
import com.fabian.mifz150.ui.photos.PhotoAttachments
import com.fabian.mifz150.util.Format

@Composable
fun MaintenanceFormScreen(onDone: () -> Unit) {
    val vm = appViewModel { c, h -> MaintenanceFormViewModel(h, c.maintenance, c.garage, c.attachments, c.clock) }
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.done) { if (state.done) onDone() }
    val form = state.form

    FormScaffold(
        title = if (state.isEditing) "Editar registro" else "¿Qué le hiciste?",
        onBack = onDone,
        onSave = vm::save,
        saveEnabled = form.isValid,
        onDelete = if (state.isEditing) vm::delete else null,
    ) {
        DropdownField(
            label = "Qué se hizo",
            options = MaintenanceType.entries,
            selected = form.type,
            optionLabel = { "${it.label} · ${it.part.label}" },
            onSelect = { vm.update(form.copy(type = it)) },
            icon = Icons.Rounded.Build,
        )
        DateField(form.date, { vm.update(form.copy(date = it)) }, "Fecha", allowClear = false)
        NumberField(
            form.odometerKm, { vm.update(form.copy(odometerKm = it)) }, "Kilometraje en ese momento",
            icon = Icons.Rounded.Speed, suffix = "km", maxDigits = 7,
            supportingText = if (state.currentKm > 0) "Hoy la moto marca ${Format.km(state.currentKm)}" else null,
        )
        MoneyField(form.cost, { vm.update(form.copy(cost = it)) }, "¿Cuánto costó?", icon = Icons.Rounded.Payments)
        AppTextField(
            form.place, { vm.update(form.copy(place = it)) }, "Taller o mecánico",
            icon = Icons.Rounded.Store, capitalization = KeyboardCapitalization.Words,
        )
        AppTextField(
            form.notes, { vm.update(form.copy(notes = it)) }, "Notas: qué le hicieron, qué aceite, etc.",
            icon = Icons.AutoMirrored.Rounded.Notes, singleLine = false,
        )
        PhotoAttachments(vm.photos, "Fotos (factura, antes y después…)")
    }
}
