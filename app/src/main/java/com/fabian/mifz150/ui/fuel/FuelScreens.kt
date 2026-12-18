package com.fabian.mifz150.ui.fuel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fabian.mifz150.data.local.FuelEntity
import com.fabian.mifz150.ui.appViewModel
import com.fabian.mifz150.ui.components.AppTextField
import com.fabian.mifz150.ui.components.DateField
import com.fabian.mifz150.ui.components.EmptyState
import com.fabian.mifz150.ui.components.FormScaffold
import com.fabian.mifz150.ui.components.MoneyField
import com.fabian.mifz150.ui.components.NumberField
import com.fabian.mifz150.ui.components.StatusPill
import com.fabian.mifz150.ui.photos.PhotoAttachments
import com.fabian.mifz150.ui.theme.MiFzTheme
import com.fabian.mifz150.ui.theme.NumberStyle
import com.fabian.mifz150.util.Format

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuelScreen(onBack: () -> Unit, onAdd: () -> Unit, onOpen: (Long) -> Unit) {
    val vm = appViewModel { c, _ -> FuelViewModel(c.fuel) }
    val state by vm.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Gasolina") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Volver") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onAdd, icon = { Icon(Icons.Rounded.Add, null) }, text = { Text("Tanqueé") })
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { StatsCard(state) }
            if (state.loaded && state.fills.isEmpty()) {
                item {
                    EmptyState(
                        Icons.Rounded.LocalGasStation,
                        "Sin tanqueadas",
                        "Cada vez que tanquees, anota el kilometraje y los galones. Con dos tanqueadas llenas ya te digo cuánto rinde.",
                    )
                }
            }
            items(state.fills, key = { it.id }) { fill ->
                FillCard(fill, state.kmPerGallonById[fill.id], onClick = { onOpen(fill.id) }, modifier = Modifier.animateItem())
            }
        }
    }
}

@Composable
private fun StatsCard(state: FuelState) {
    val colors = MiFzTheme.moto
    val s = state.stats
    Card(shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(colors.outlineStart.copy(alpha = 0.2f), colors.ok.copy(alpha = 0.14f))))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Rendimiento promedio", style = MaterialTheme.typography.labelLarge)
            Text(s.averageKmPerGallon?.let { "${Format.decimal(it)} km/gal" } ?: "— km/gal", style = NumberStyle)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Stat("Última", s.lastKmPerGallon?.let { "${Format.decimal(it)} km/gal" } ?: "—", Modifier.weight(1f))
                Stat("Galón promedio", s.averagePricePerGallon?.let(Format::cop) ?: "—", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Stat("Gasolina por km", s.costPerKm?.let { Format.cop(it.toLong()) } ?: "—", Modifier.weight(1f))
                Stat("Total gastado", Format.cop(s.totalSpent), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun FillCard(fill: FuelEntity, kmPerGallon: Double?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)) {
                Icon(Icons.Rounded.LocalGasStation, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(10.dp).size(22.dp))
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text("${Format.decimal(fill.gallons)} gal · ${Format.cop(fill.totalCop)}", style = MaterialTheme.typography.titleSmall)
                Text(
                    listOfNotNull(Format.date(fill.date), Format.km(fill.odometerKm), fill.station, if (fill.fullTank) null else "parcial")
                        .joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            kmPerGallon?.let { StatusPill("${Format.decimal(it)} km/gal", MiFzTheme.moto.ok) }
        }
    }
}

@Composable
fun FuelFormScreen(onDone: () -> Unit) {
    val vm = appViewModel { c, h -> FuelFormViewModel(h, c.fuel, c.odometer, c.attachments, c.clock) }
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.done) { if (state.done) onDone() }
    val form = state.form

    FormScaffold(
        title = if (state.isEditing) "Editar tanqueada" else "¿Cuánto le echaste?",
        onBack = onDone,
        onSave = vm::save,
        saveEnabled = form.isValid,
        onDelete = if (state.isEditing) vm::delete else null,
    ) {
        DateField(form.date, { vm.update(form.copy(date = it)) }, "Fecha", allowClear = false)
        NumberField(
            form.odometerKm, { vm.update(form.copy(odometerKm = it)) }, "Kilometraje *",
            icon = Icons.Rounded.Speed, suffix = "km", maxDigits = 7,
        )
        OutlinedTextField(
            value = form.gallons,
            onValueChange = { text -> vm.update(form.copy(gallons = text.filter { it.isDigit() || it == ',' || it == '.' }.take(6))) },
            label = { Text("Galones *") },
            leadingIcon = { Icon(Icons.Rounded.WaterDrop, null) },
            suffix = { Text("gal") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
        )
        MoneyField(
            form.total, { vm.update(form.copy(total = it)) }, "Valor total *", icon = Icons.Rounded.Payments,
            supportingText = form.pricePerGallon?.let { "Galón a ${Format.cop(it)}" },
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Tanque lleno", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Para medir el consumo, llénalo hasta el mismo punto cada vez",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = form.fullTank, onCheckedChange = { vm.update(form.copy(fullTank = it)) })
        }
        AppTextField(
            form.station, { vm.update(form.copy(station = it)) }, "Estación",
            icon = Icons.Rounded.Store, capitalization = KeyboardCapitalization.Words,
        )
        AppTextField(form.notes, { vm.update(form.copy(notes = it)) }, "Notas", icon = Icons.AutoMirrored.Rounded.Notes, singleLine = false)
        PhotoAttachments(vm.photos, "Foto del recibo")
    }
}
