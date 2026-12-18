package com.fabian.mifz150.ui.plan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fabian.mifz150.data.local.PlanKind
import com.fabian.mifz150.domain.MotoPart
import com.fabian.mifz150.ui.appViewModel
import com.fabian.mifz150.ui.components.AppTextField
import com.fabian.mifz150.ui.components.DropdownField
import com.fabian.mifz150.ui.components.FormScaffold
import com.fabian.mifz150.ui.components.MoneyField

@Composable
fun PlanFormScreen(onDone: () -> Unit) {
    val vm = appViewModel { c, h -> PlanFormViewModel(h, c.shopping, c.clock) }
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.done) { if (state.done) onDone() }
    val form = state.form

    FormScaffold(
        title = when {
            state.isEditing -> "Editar"
            form.kind == PlanKind.WISH -> "¿Qué quieres comprar?"
            else -> "¿Qué hay que hacerle?"
        },
        onBack = onDone,
        onSave = vm::save,
        saveEnabled = form.isValid,
        onDelete = if (state.isEditing) vm::delete else null,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = form.kind == PlanKind.WISH,
                onClick = { vm.update(form.copy(kind = PlanKind.WISH)) },
                label = { Text("Quiero comprar") },
            )
            FilterChip(
                selected = form.kind == PlanKind.TODO,
                onClick = { vm.update(form.copy(kind = PlanKind.TODO)) },
                label = { Text("Por hacer") },
            )
        }
        AppTextField(form.title, { vm.update(form.copy(title = it)) }, "Qué *", icon = Icons.Rounded.Edit)
        MoneyField(form.estimatedCost, { vm.update(form.copy(estimatedCost = it)) }, "Costo aproximado", icon = Icons.Rounded.Payments)
        DropdownField(
            "Parte de la moto", MotoPart.entries, form.part, { it.label },
            { vm.update(form.copy(part = it)) }, icon = Icons.Rounded.Category,
        )
        Text("Prioridad", style = MaterialTheme.typography.titleSmall)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            PriorityLabels.forEachIndexed { index, label ->
                SegmentedButton(
                    selected = form.priority == index,
                    onClick = { vm.update(form.copy(priority = index)) },
                    shape = SegmentedButtonDefaults.itemShape(index, PriorityLabels.size),
                ) { Text(label) }
            }
        }
        AppTextField(
            form.notes, { vm.update(form.copy(notes = it)) }, "Notas (link, referencia, dónde la venden…)",
            icon = Icons.AutoMirrored.Rounded.Notes, singleLine = false,
        )
    }
}
