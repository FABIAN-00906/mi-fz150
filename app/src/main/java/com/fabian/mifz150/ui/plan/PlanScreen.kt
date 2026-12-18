package com.fabian.mifz150.ui.plan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.ShoppingCartCheckout
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fabian.mifz150.data.local.PlanItemEntity
import com.fabian.mifz150.data.local.PlanKind
import com.fabian.mifz150.ui.appViewModel
import com.fabian.mifz150.ui.components.AppTextField
import com.fabian.mifz150.ui.components.EmptyState
import com.fabian.mifz150.ui.components.MoneyField
import com.fabian.mifz150.ui.components.StatusPill
import com.fabian.mifz150.ui.theme.MiFzTheme
import com.fabian.mifz150.util.Format

val PriorityLabels = listOf("Baja", "Media", "Alta")

@Composable
fun PlanScreen(contentPadding: PaddingValues, onAdd: (PlanKind) -> Unit, onOpen: (Long) -> Unit) {
    val vm = appViewModel { c, _ -> PlanViewModel(c.shopping) }
    val state by vm.state.collectAsStateWithLifecycle()
    var buying by remember { mutableStateOf<PlanItemEntity?>(null) }
    var showDone by rememberSaveable { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding())) {
        LazyColumn(
            contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Text("Planes", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        if (state.kind == PlanKind.WISH) {
                            "Por comprar: ${Format.cop(state.pendingCost)} estimado"
                        } else {
                            "${state.pending.size} pendientes por hacerle a la moto"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item {
                PrimaryTabRow(selectedTabIndex = state.kind.ordinal) {
                    Tab(
                        selected = state.kind == PlanKind.WISH,
                        onClick = { vm.setKind(PlanKind.WISH) },
                        text = { Text("Quiero comprar") },
                        icon = { Icon(Icons.Rounded.Favorite, null) },
                    )
                    Tab(
                        selected = state.kind == PlanKind.TODO,
                        onClick = { vm.setKind(PlanKind.TODO) },
                        text = { Text("Por hacer") },
                        icon = { Icon(Icons.Rounded.Checklist, null) },
                    )
                }
            }
            if (state.loaded && state.pending.isEmpty() && state.done.isEmpty()) {
                item {
                    if (state.kind == PlanKind.WISH) {
                        EmptyState(Icons.Rounded.Favorite, "Lista vacía", "Anota lo que le quieres comprar a la moto: exploradoras, maletero, slider…")
                    } else {
                        EmptyState(Icons.Rounded.Checklist, "Nada pendiente", "Anota lo que le tienes que hacer: cambiar un bombillo, revisar un ruido…")
                    }
                }
            }
            items(state.pending, key = { it.id }) { item ->
                PlanItemCard(
                    item,
                    onToggle = { if (item.kind == PlanKind.WISH) buying = item else vm.toggle(item) },
                    onClick = { onOpen(item.id) },
                    modifier = Modifier.animateItem(),
                )
            }
            if (state.done.isNotEmpty()) {
                item {
                    TextButton(onClick = { showDone = !showDone }, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(if (showDone) "Ocultar terminados (${state.done.size})" else "Ver terminados (${state.done.size})")
                    }
                }
                if (showDone) {
                    items(state.done, key = { it.id }) { item ->
                        PlanItemCard(item, onToggle = { vm.toggle(item) }, onClick = { onOpen(item.id) }, modifier = Modifier.animateItem())
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { onAdd(state.kind) },
            icon = { Icon(Icons.Rounded.Add, null) },
            text = { Text(if (state.kind == PlanKind.WISH) "Quiero algo" else "Pendiente") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = contentPadding.calculateBottomPadding() + 16.dp),
        )
    }

    buying?.let { item ->
        BoughtDialog(
            item = item,
            onDismiss = { buying = null },
            onConfirm = { price, brand, store ->
                vm.markBought(item, price, brand, store)
                buying = null
            },
        )
    }
}

@Composable
private fun PlanItemCard(item: PlanItemEntity, onToggle: () -> Unit, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val priorityColor = when (item.priority) {
        2 -> MiFzTheme.moto.overdue
        1 -> MiFzTheme.moto.soon
        else -> MiFzTheme.moto.ok
    }
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(Modifier.padding(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (item.kind == PlanKind.WISH && !item.done) {
                IconButton(onClick = onToggle) {
                    Icon(Icons.Rounded.ShoppingCartCheckout, "Ya lo compré", tint = MaterialTheme.colorScheme.tertiary)
                }
            } else {
                Checkbox(checked = item.done, onCheckedChange = { onToggle() })
            }
            Column(Modifier.weight(1f)) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleSmall,
                    textDecoration = if (item.done) TextDecoration.LineThrough else null,
                )
                val detail = listOfNotNull(
                    item.part?.label,
                    item.estimatedCostCop?.let { "≈ " + Format.cop(it) },
                    item.completedOn?.let { "Listo el " + Format.date(it) },
                ).joinToString(" · ")
                if (detail.isNotEmpty()) {
                    Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (!item.done) StatusPill(PriorityLabels[item.priority.coerceIn(0, 2)], priorityColor)
        }
    }
}

@Composable
private fun BoughtDialog(item: PlanItemEntity, onDismiss: () -> Unit, onConfirm: (Long, String?, String?) -> Unit) {
    var price by rememberSaveable { mutableStateOf(item.estimatedCostCop?.toString().orEmpty()) }
    var brand by rememberSaveable { mutableStateOf("") }
    var store by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("¡Compraste ${item.title.lowercase()}!") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Lo paso a tus compras. ¿Cuánto pagaste?")
                MoneyField(price, { price = it }, "Precio")
                AppTextField(brand, { brand = it }, "Marca")
                AppTextField(store, { store = it }, "Dónde")
            }
        },
        confirmButton = {
            TextButton(
                onClick = { price.toLongOrNull()?.let { onConfirm(it, brand.trim().ifEmpty { null }, store.trim().ifEmpty { null }) } },
                enabled = price.toLongOrNull() != null,
            ) { Text("Guardar compra") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
