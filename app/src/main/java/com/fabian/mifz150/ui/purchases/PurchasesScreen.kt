package com.fabian.mifz150.ui.purchases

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.background
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fabian.mifz150.data.local.PurchaseEntity
import com.fabian.mifz150.ui.appViewModel
import com.fabian.mifz150.ui.components.AnimatedProgressBar
import com.fabian.mifz150.ui.components.EmptyState
import com.fabian.mifz150.ui.components.icon
import com.fabian.mifz150.ui.theme.MiFzTheme
import com.fabian.mifz150.ui.theme.NumberStyle
import com.fabian.mifz150.util.Format

@Composable
fun PurchasesScreen(contentPadding: PaddingValues, onAdd: () -> Unit, onOpen: (Long) -> Unit, onOpenExpenses: () -> Unit) {
    val vm = appViewModel { c, _ -> PurchasesViewModel(c.shopping, c.clock) }
    val state by vm.state.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding())) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = contentPadding.calculateBottomPadding() + 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(
                    "Compras",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                )
            }
            item { TotalsCard(state, onOpenExpenses) }
            if (state.loaded && state.purchases.isEmpty()) {
                item {
                    EmptyState(
                        Icons.Rounded.ShoppingBag,
                        "Nada comprado todavía",
                        "Registra lo que le compras a la moto: la llanta, la marca, cuánto valió y dónde la compraste.",
                    )
                }
            }
            items(state.purchases, key = { it.id }) { purchase ->
                PurchaseCard(purchase, onClick = { onOpen(purchase.id) }, modifier = Modifier.animateItem())
            }
        }
        ExtendedFloatingActionButton(
            onClick = onAdd,
            icon = { Icon(Icons.Rounded.Add, null) },
            text = { Text("Nueva compra") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = contentPadding.calculateBottomPadding() + 16.dp),
        )
    }
}

@Composable
private fun TotalsCard(state: PurchasesState, onOpenExpenses: () -> Unit) {
    val colors = MiFzTheme.moto
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(colors.outlineEnd.copy(alpha = 0.22f), colors.outlineStart.copy(alpha = 0.12f))))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("Total invertido en la moto", style = MaterialTheme.typography.labelLarge)
            Text(Format.cop(state.total), style = NumberStyle)
            Text(
                "Este año: ${Format.cop(state.thisYear)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            state.byPart.take(4).forEach { (part, amount) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(part?.label ?: "Sin parte", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Text(Format.cop(amount), style = MaterialTheme.typography.labelMedium)
                }
                AnimatedProgressBar(
                    if (state.total == 0L) 0f else amount.toFloat() / state.total,
                    MaterialTheme.colorScheme.tertiary,
                )
            }
            TextButton(onClick = onOpenExpenses, contentPadding = PaddingValues(0.dp)) {
                Icon(Icons.Rounded.BarChart, null)
                Text(" Ver todos los gastos en gráficas")
            }
        }
    }
}

@Composable
private fun PurchaseCard(purchase: PurchaseEntity, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)) {
                Icon(
                    purchase.part?.icon ?: Icons.Rounded.ShoppingBag,
                    null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.padding(10.dp).size(22.dp),
                )
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(purchase.name, style = MaterialTheme.typography.titleSmall)
                Text(
                    listOfNotNull(purchase.brand, Format.date(purchase.date), purchase.store).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(Format.cop(purchase.priceCop), style = MaterialTheme.typography.titleSmall)
        }
    }
}
