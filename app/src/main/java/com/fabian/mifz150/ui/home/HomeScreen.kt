package com.fabian.mifz150.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fabian.mifz150.data.local.MotorcycleEntity
import com.fabian.mifz150.domain.DueState
import com.fabian.mifz150.domain.OdometerEstimate
import com.fabian.mifz150.domain.MaintenanceType
import com.fabian.mifz150.domain.MotoLook
import com.fabian.mifz150.domain.MotoPart
import com.fabian.mifz150.ui.appViewModel
import com.fabian.mifz150.ui.components.NumberField
import com.fabian.mifz150.ui.components.ReminderRow
import com.fabian.mifz150.ui.components.SectionCard
import com.fabian.mifz150.ui.components.StatusPill
import com.fabian.mifz150.ui.components.dueColor
import com.fabian.mifz150.ui.components.expiryColor
import com.fabian.mifz150.ui.components.icon
import com.fabian.mifz150.ui.moto.InteractiveMoto
import com.fabian.mifz150.ui.theme.MiFzTheme
import com.fabian.mifz150.ui.theme.NumberStyle
import com.fabian.mifz150.util.Format
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun HomeScreen(
    contentPadding: PaddingValues,
    onAddMaintenance: (MaintenanceType?) -> Unit,
    onOpenMaintenance: (Long) -> Unit,
    onAddPurchase: (MotoPart?) -> Unit,
    onOpenPurchase: (Long) -> Unit,
    onOpenDocument: (Long) -> Unit,
    onOpenFuel: () -> Unit,
    onAddFuel: () -> Unit,
    onOpenExpenses: () -> Unit,
) {
    val vm = appViewModel { c, _ -> HomeViewModel(c.garage, c.maintenance, c.shopping, c.odometer, c.fuel, c.settings, c.clock) }
    val state by vm.state.collectAsStateWithLifecycle()
    val look by vm.look.collectAsStateWithLifecycle()
    var editingKm by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = state.selectedPart != null) { vm.select(null) }

    LazyColumn(
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { Header(state) }
        item {
            OdometerCard(state.moto, state.odometer, onEdit = { editingKm = true }, modifier = Modifier.padding(horizontal = 16.dp))
        }
        item {
            MotoStage(
                selected = state.selectedPart,
                partStates = state.partStates,
                onSelect = vm::select,
                look = look,
                motoColorName = state.moto?.color,
                onLookChange = vm::setLook,
            )
        }
        item { PartChips(state.selectedPart, state.partStates, vm::select) }
        item {
            AnimatedContent(
                targetState = state.selectedPart,
                transitionSpec = {
                    (fadeIn(tween(300)) + slideInVertically(tween(300)) { it / 6 }) togetherWith fadeOut(tween(150))
                },
                label = "panel",
                modifier = Modifier.padding(horizontal = 16.dp),
            ) { part ->
                if (part == null) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        QuickCards(state, onOpenFuel, onAddFuel, onOpenExpenses)
                        Summary(state, onAddMaintenance, onOpenDocument)
                    }
                } else {
                    PartPanel(state, part, onAddMaintenance, onOpenMaintenance, onAddPurchase, onOpenPurchase, onOpenFuel)
                }
            }
        }
    }

    if (editingKm) {
        OdometerDialog(
            current = state.moto?.odometerKm ?: 0,
            onDismiss = { editingKm = false },
            onSave = {
                vm.updateOdometer(it)
                editingKm = false
            },
        )
    }
}

@Composable
private fun Header(state: HomeState) {
    val name = state.rider?.let { it.nickname ?: it.name.substringBefore(' ') }.orEmpty()
    Column(Modifier.padding(horizontal = 20.dp)) {
        Text(
            if (name.isBlank()) "¿Qué más?" else "¿Qué más, $name?",
            style = MaterialTheme.typography.headlineMedium,
        )
        val moto = state.moto
        if (moto != null) {
            Text(
                listOfNotNull("${moto.brand} ${moto.line}", moto.modelYear.toString(), moto.plate).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun OdometerCard(moto: MotorcycleEntity?, estimate: OdometerEstimate?, onEdit: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MiFzTheme.moto
    Card(
        onClick = onEdit,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(
            Modifier
                .background(Brush.horizontalGradient(listOf(colors.outlineStart.copy(alpha = 0.18f), colors.outlineEnd.copy(alpha = 0.12f))))
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Speed, null, tint = MaterialTheme.colorScheme.secondary)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(Format.km(moto?.odometerKm ?: 0), style = NumberStyle)
                val updated = moto?.odometerUpdatedOn
                Text(
                    if (updated == null) {
                        "Toca para poner el kilometraje"
                    } else {
                        "Actualizado " + Format.relativeDays(-ChronoUnit.DAYS.between(updated, LocalDate.now()))
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (estimate != null && estimate.isEstimated) {
                    Text(
                        "Hoy debe ir en ≈ ${Format.km(estimate.estimatedKm)}" +
                            (estimate.kmPerDay?.let { " (ruedas ~${Format.decimal(it)} km/día)" } ?: ""),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
            Icon(Icons.Rounded.Edit, "Actualizar kilometraje", tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun MotoStage(
    selected: MotoPart?,
    partStates: Map<MotoPart, DueState>,
    onSelect: (MotoPart?) -> Unit,
    look: MotoLook,
    motoColorName: String?,
    onLookChange: (MotoLook) -> Unit,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1.3f)
            .clipToBounds()
            .background(Brush.radialGradient(listOf(MiFzTheme.moto.glow.copy(alpha = 0.25f), MaterialTheme.colorScheme.background))),
    ) {
        InteractiveMoto(
            selected = selected,
            partStates = partStates,
            onSelect = onSelect,
            modifier = Modifier.matchParentSize(),
            showControls = true,
            look = look,
            motoColorName = motoColorName,
            onLookChange = onLookChange,
        )
        AnimatedVisibility(
            visible = selected == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.TouchApp, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    " Toca una parte · arrastra para girarla",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        AnimatedVisibility(
            visible = selected != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
        ) {
            IconButton(onClick = { onSelect(null) }) { Icon(Icons.Rounded.Close, "Ver toda la moto") }
        }
    }
}

@Composable
private fun PartChips(selected: MotoPart?, states: Map<MotoPart, DueState>, onSelect: (MotoPart?) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(MotoPart.entries, key = { it.name }) { part ->
            val color = dueColor(states[part] ?: DueState.NO_INTERVAL)
            FilterChip(
                selected = part == selected,
                onClick = { onSelect(if (part == selected) null else part) },
                label = { Text(part.label) },
                leadingIcon = { Icon(part.icon, null, tint = color) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = color.copy(alpha = 0.2f),
                ),
            )
        }
    }
}

@Composable
private fun Summary(
    state: HomeState,
    onAddMaintenance: (MaintenanceType?) -> Unit,
    onOpenDocument: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (state.documentAlerts.isNotEmpty()) {
            SectionCard("Papeles", icon = Icons.Rounded.Description) {
                state.documentAlerts.forEach { alert ->
                    val days = alert.status.daysLeft ?: 0
                    Row(
                        Modifier.fillMaxWidth().clickable { onOpenDocument(alert.document.id) }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(alert.document.type.label, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                        StatusPill(
                            if (days < 0) "Vencido" else "Vence ${Format.relativeDays(days)}",
                            expiryColor(alert.status.state),
                        )
                    }
                }
            }
        }
        val urgent = state.urgent
        SectionCard(
            if (urgent.isEmpty()) "Todo al día" else "Lo que toca pronto",
            icon = Icons.Rounded.LocalFireDepartment,
            action = { TextButton(onClick = { onAddMaintenance(null) }) { Text("Registrar") } },
        ) {
            if (urgent.isEmpty()) {
                Text(
                    "Nada urgente por ahora. Toca una parte de la moto para ver su historial, " +
                        "o registra lo último que le hiciste para que te avise a tiempo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                urgent.take(5).forEachIndexed { i, reminder ->
                    if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ReminderRow(reminder, onAdd = { onAddMaintenance(reminder.type) })
                }
            }
        }
        val pending = state.reminders.count { it.state == DueState.NEVER_DONE }
        if (pending > 0) {
            Text(
                "Hay $pending cosas sin ningún registro. Toca cada parte de la moto y dime cuándo fue la última vez.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun PartPanel(
    state: HomeState,
    part: MotoPart,
    onAddMaintenance: (MaintenanceType?) -> Unit,
    onOpenMaintenance: (Long) -> Unit,
    onAddPurchase: (MotoPart?) -> Unit,
    onOpenPurchase: (Long) -> Unit,
    onOpenFuel: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionCard(part.label, icon = part.icon) {
            Text(part.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (part == MotoPart.TANK) {
                FilledTonalButton(onClick = onOpenFuel) {
                    Icon(Icons.Rounded.LocalGasStation, null)
                    Text(" Tanqueadas y consumo")
                }
            }
            state.remindersFor(part).forEachIndexed { i, reminder ->
                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ReminderRow(reminder, onAdd = { onAddMaintenance(reminder.type) })
            }
        }
        val recent = state.recentByPart[part].orEmpty()
        if (recent.isNotEmpty()) {
            SectionCard("Lo último que le hiciste") {
                recent.forEach { record ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onOpenMaintenance(record.id) }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(record.type.label, style = MaterialTheme.typography.titleSmall)
                            Text(
                                listOfNotNull(Format.date(record.date), record.odometerKm?.let(Format::km), record.place)
                                    .joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        record.costCop?.let { Text(Format.cop(it), style = MaterialTheme.typography.titleSmall) }
                    }
                }
            }
        }
        SectionCard(
            "Compras para esta parte",
            action = {
                FilledTonalButton(onClick = { onAddPurchase(part) }) {
                    Icon(Icons.Rounded.AddShoppingCart, null)
                    Text(" Agregar")
                }
            },
        ) {
            val purchases = state.purchasesByPart[part].orEmpty()
            if (purchases.isEmpty()) {
                Text(
                    "Todavía no hay compras para ${part.label.lowercase()}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            purchases.forEach { purchase ->
                Row(
                    Modifier.fillMaxWidth().clickable { onOpenPurchase(purchase.id) }.padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(purchase.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            listOfNotNull(purchase.brand, Format.date(purchase.date)).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(Format.cop(purchase.priceCop), style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

@Composable
private fun QuickCards(state: HomeState, onOpenFuel: () -> Unit, onAddFuel: () -> Unit, onOpenExpenses: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        QuickCard(
            title = "Gasolina",
            value = state.fuel?.averageKmPerGallon?.let { "${Format.decimal(it)} km/gal" } ?: "Registrar",
            icon = Icons.Rounded.LocalGasStation,
            color = MaterialTheme.colorScheme.secondary,
            onClick = if (state.fuel == null) onAddFuel else onOpenFuel,
            modifier = Modifier.weight(1f),
        )
        QuickCard(
            title = "Gastos",
            value = "Ver gráficas",
            icon = Icons.Rounded.BarChart,
            color = MaterialTheme.colorScheme.tertiary,
            onClick = onOpenExpenses,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun QuickCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            Modifier.fillMaxWidth().background(color.copy(alpha = 0.12f)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, null, tint = color)
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun OdometerDialog(current: Int, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    var value by rememberSaveable { mutableStateOf(current.takeIf { it > 0 }?.toString().orEmpty()) }
    val km = value.toIntOrNull()
    val tooLow = km != null && km < current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("¿Cuánto marca el tablero?") },
        text = {
            NumberField(
                value, { value = it }, "Kilometraje", suffix = "km", maxDigits = 7,
                isError = tooLow,
                supportingText = if (tooLow) "Es menor a lo que tenías (${Format.km(current)})" else null,
            )
        },
        confirmButton = {
            TextButton(onClick = { km?.let(onSave) }, enabled = km != null && !tooLow) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
