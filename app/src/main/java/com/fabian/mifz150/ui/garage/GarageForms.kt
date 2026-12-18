package com.fabian.mifz150.ui.garage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fabian.mifz150.domain.DocumentType
import com.fabian.mifz150.domain.MaintenanceType
import com.fabian.mifz150.domain.ServiceInterval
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
fun RiderFormScreen(onDone: () -> Unit) {
    val vm = appViewModel { c, _ -> RiderFormViewModel(c.garage) }
    val form by vm.form.collectAsStateWithLifecycle()
    val done by vm.done.collectAsStateWithLifecycle()
    LaunchedEffect(done) { if (done) onDone() }
    FormScaffold("Mis datos", onBack = onDone, onSave = vm::save, saveEnabled = form.isValid) {
        RiderFields(form, vm::update)
    }
}

@Composable
fun MotoFormScreen(onDone: () -> Unit) {
    val vm = appViewModel { c, _ -> MotoFormViewModel(c.garage, c.attachments) }
    val form by vm.form.collectAsStateWithLifecycle()
    val done by vm.done.collectAsStateWithLifecycle()
    LaunchedEffect(done) { if (done) onDone() }
    FormScaffold("Mi moto", onBack = onDone, onSave = vm::save, saveEnabled = form.isValid) {
        MotoBasicFields(form, vm::update)
        FieldGroupTitle("Licencia de tránsito (tarjeta de propiedad)")
        TransitLicenseFields(form, vm::update)
        PhotoAttachments(vm.photos, "Fotos de la tarjeta (por ambos lados)")
    }
}

@Composable
fun DocumentFormScreen(onDone: () -> Unit) {
    val vm = appViewModel { c, h -> DocumentFormViewModel(h, c.garage, c.attachments) }
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.done) { if (state.done) onDone() }
    val form = state.form
    FormScaffold(
        title = if (state.isEditing) form.type.label else "Nuevo documento",
        onBack = onDone,
        onSave = vm::save,
        saveEnabled = form.isValid,
        onDelete = if (state.isEditing) vm::delete else null,
    ) {
        DropdownField(
            "Tipo", DocumentType.entries, form.type, { it.label },
            { vm.update(form.copy(type = it)) }, icon = Icons.Rounded.Description,
        )
        AppTextField(form.number, { vm.update(form.copy(number = it)) }, "Número / póliza", icon = Icons.Rounded.Numbers)
        AppTextField(
            form.issuer, { vm.update(form.copy(issuer = it)) },
            if (form.type == DocumentType.TECNOMECANICA) "CDA" else "Aseguradora / entidad",
            icon = Icons.Rounded.Business,
        )
        DateField(form.issuedOn, vm::updateIssued, "Expedición")
        DateField(
            form.expiresOn, { vm.update(form.copy(expiresOn = it)) },
            if (form.type.expires) "Vence *" else "Vence",
            supportingText = if (form.type.expires) "Te aviso 30, 15, 7, 3 y 1 día antes" else null,
        )
        MoneyField(form.cost, { vm.update(form.copy(cost = it)) }, "¿Cuánto costó?", icon = Icons.Rounded.Payments)
        AppTextField(form.notes, { vm.update(form.copy(notes = it)) }, "Notas", icon = Icons.AutoMirrored.Rounded.Notes, singleLine = false)
        PhotoAttachments(vm.photos, "Fotos del documento (por ambos lados)")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntervalsScreen(onBack: () -> Unit) {
    val vm = appViewModel { c, _ -> IntervalsViewModel(c.maintenance) }
    val intervals by vm.intervals.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<MaintenanceType?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Cada cuánto toca") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Volver") } },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text(
                    "Valores sugeridos para la FZ 150 2.0. Lo que llegue primero, kilómetros o días, manda. " +
                        "Ajústalos a lo que te diga tu mecánico o el aceite que uses.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(MaintenanceType.entries, key = { it.name }) { type ->
                val interval = intervals[type] ?: type.defaultInterval
                Card(
                    onClick = { editing = type },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(type.label, style = MaterialTheme.typography.titleSmall)
                            Text(type.part.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(describe(interval), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }

    editing?.let { type ->
        IntervalDialog(
            type = type,
            current = intervals[type] ?: type.defaultInterval,
            onDismiss = { editing = null },
            onSave = {
                vm.save(type, it)
                editing = null
            },
            onReset = {
                vm.reset(type)
                editing = null
            },
        )
    }
}

private fun describe(interval: ServiceInterval): String = when {
    interval.isEmpty -> "Solo registro"
    else -> listOfNotNull(interval.km?.let(Format::km), interval.days?.let { "$it días" }).joinToString(" / ")
}

@Composable
private fun IntervalDialog(
    type: MaintenanceType,
    current: ServiceInterval,
    onDismiss: () -> Unit,
    onSave: (ServiceInterval) -> Unit,
    onReset: () -> Unit,
) {
    var km by rememberSaveable { mutableStateOf(current.km?.toString().orEmpty()) }
    var days by rememberSaveable { mutableStateOf(current.days?.toString().orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(type.label) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(km, { km = it }, "Cada cuántos km", suffix = "km", maxDigits = 6)
                NumberField(days, { days = it }, "Cada cuántos días", suffix = "días", maxDigits = 4)
                Text(
                    "Vacío = sin aviso. De fábrica: ${describe(type.defaultInterval)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(ServiceInterval(km.toIntOrNull()?.takeIf { it > 0 }, days.toIntOrNull()?.takeIf { it > 0 }))
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onReset) { Text("Restaurar") } },
    )
}
