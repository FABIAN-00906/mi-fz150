package com.fabian.mifz150.ui.history

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fabian.mifz150.data.local.MaintenanceEntity
import com.fabian.mifz150.domain.MotoPart
import com.fabian.mifz150.ui.appViewModel
import com.fabian.mifz150.ui.components.EmptyState
import com.fabian.mifz150.ui.components.icon
import com.fabian.mifz150.util.Format

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistoryScreen(contentPadding: PaddingValues, onAdd: () -> Unit, onOpen: (Long) -> Unit) {
    val vm = appViewModel { c, _ -> HistoryViewModel(c.maintenance) }
    val state by vm.state.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding())) {
        LazyColumn(
            contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Text("Historial", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "${state.count} registros · ${Format.cop(state.totalSpent)} invertidos",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(selected = state.filter == null, onClick = { vm.setFilter(null) }, label = { Text("Todo") })
                    }
                    items(MotoPart.entries, key = { it.name }) { part ->
                        FilterChip(
                            selected = state.filter == part,
                            onClick = { vm.setFilter(if (state.filter == part) null else part) },
                            label = { Text(part.label) },
                            leadingIcon = { Icon(part.icon, null, Modifier.size(18.dp)) },
                        )
                    }
                }
            }
            if (state.loaded && state.months.isEmpty()) {
                item {
                    EmptyState(
                        Icons.Rounded.History,
                        "Sin registros todavía",
                        "Cada vez que lleves la moto al taller, le cambies el aceite o le tensiones la cadena, regístralo aquí.",
                    )
                }
            }
            state.months.forEach { (month, records) ->
                stickyHeader(key = month.toString()) {
                    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            Format.monthYear(month.atDay(1)),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        )
                    }
                }
                items(records, key = { it.id }) { record ->
                    RecordCard(record, onClick = { onOpen(record.id) }, modifier = Modifier.animateItem())
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = onAdd,
            icon = { Icon(Icons.Rounded.Add, null) },
            text = { Text("Registrar") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = contentPadding.calculateBottomPadding() + 16.dp),
        )
    }
}

@Composable
private fun RecordCard(record: MaintenanceEntity, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)) {
                Icon(
                    record.type.part.icon,
                    null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(10.dp).size(22.dp),
                )
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(record.type.label, style = MaterialTheme.typography.titleSmall)
                Text(
                    listOfNotNull(Format.date(record.date), record.odometerKm?.let(Format::km), record.place)
                        .joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                record.notes?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                }
            }
            record.costCop?.let { Text(Format.cop(it), style = MaterialTheme.typography.titleSmall) }
        }
    }
}

