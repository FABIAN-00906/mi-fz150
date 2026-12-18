package com.fabian.mifz150.ui.expenses

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.fabian.mifz150.data.repository.ExpensesRepository
import com.fabian.mifz150.domain.ExpenseCategory
import com.fabian.mifz150.domain.ExpenseSummary
import com.fabian.mifz150.domain.MonthExpenses
import com.fabian.mifz150.ui.appViewModel
import com.fabian.mifz150.ui.components.AnimatedProgressBar
import com.fabian.mifz150.ui.components.EmptyState
import com.fabian.mifz150.ui.components.SectionCard
import com.fabian.mifz150.ui.theme.MiFzTheme
import com.fabian.mifz150.ui.theme.NumberStyle
import com.fabian.mifz150.util.Format
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.time.format.TextStyle

class ExpensesViewModel(expenses: ExpensesRepository) : ViewModel() {
    val summary: StateFlow<ExpenseSummary?> = expenses.summary.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
fun categoryColor(category: ExpenseCategory): Color = when (category) {
    ExpenseCategory.MAINTENANCE -> MaterialTheme.colorScheme.primary
    ExpenseCategory.PURCHASES -> MaterialTheme.colorScheme.tertiary
    ExpenseCategory.FUEL -> MaterialTheme.colorScheme.secondary
    ExpenseCategory.DOCUMENTS -> MiFzTheme.moto.soon
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpensesScreen(onBack: () -> Unit) {
    val vm = appViewModel { c, _ -> ExpensesViewModel(c.expenses) }
    val summary by vm.summary.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Gastos") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Volver") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        val s = summary ?: return@Scaffold
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column {
                    Text("Todo lo que le has invertido", style = MaterialTheme.typography.labelLarge)
                    Text(Format.cop(s.total), style = NumberStyle)
                    Text(
                        listOfNotNull(
                            "Promedio ${Format.cop(s.monthlyAverage)} al mes",
                            s.costPerKm?.let { "${Format.cop(it.toLong())} por km" },
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (s.total == 0L) {
                item {
                    EmptyState(
                        Icons.Rounded.BarChart,
                        "Todavía no hay gastos",
                        "Cuando registres mantenimientos con costo, compras, tanqueadas o papeles, aquí ves en qué se va la plata.",
                    )
                }
                return@LazyColumn
            }
            item {
                SectionCard("Últimos 12 meses", icon = Icons.Rounded.BarChart) {
                    MonthlyChart(s.months)
                    Legend()
                }
            }
            item {
                SectionCard("Por tipo de gasto", icon = Icons.Rounded.Category) {
                    ExpenseCategory.entries.forEach { cat ->
                        val amount = s.byCategory[cat] ?: 0
                        if (amount > 0) BarRow(cat.label, amount, s.total, categoryColor(cat))
                    }
                }
            }
            if (s.byPart.isNotEmpty()) {
                item {
                    SectionCard("Por parte de la moto") {
                        val max = s.byPart.first().second
                        s.byPart.forEach { (part, amount) -> BarRow(part.label, amount, max, MaterialTheme.colorScheme.primary) }
                    }
                }
            }
            item {
                SectionCard("Por año", icon = Icons.Rounded.CalendarMonth) {
                    s.byYear.forEach { (year, amount) ->
                        Row {
                            Text(year.toString(), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Text(Format.cop(amount), style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BarRow(label: String, amount: Long, max: Long, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(Format.cop(amount), style = MaterialTheme.typography.labelLarge)
        }
        AnimatedProgressBar(if (max == 0L) 0f else amount.toFloat() / max, color)
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun Legend() {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ExpenseCategory.entries.forEach { cat ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(categoryColor(cat)))
                Text(" ${cat.label}", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

/** Barras apiladas por mes. Al tocar un mes se muestra su total. */
@Composable
private fun MonthlyChart(months: List<MonthExpenses>) {
    val colors = ExpenseCategory.entries.associateWith { categoryColor(it) }
    val grid = MaterialTheme.colorScheme.outlineVariant
    var selected by rememberSaveable { mutableIntStateOf(months.lastIndex) }
    val grow = remember { Animatable(0f) }
    LaunchedEffect(months) { grow.animateTo(1f, tween(700)) }
    val max = (months.maxOfOrNull { it.total } ?: 0L).coerceAtLeast(1L)
    val month = months.getOrNull(selected)

    month?.let {
        Text(
            "${it.month.month.getDisplayName(TextStyle.FULL, Format.colombia).replaceFirstChar(Char::uppercase)} ${it.month.year}: ${Format.cop(it.total)}",
            style = MaterialTheme.typography.titleSmall,
        )
    }
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(180.dp)
            .semantics { contentDescription = "Gráfica de gastos por mes" }
            .pointerInput(months) {
                detectTapGestures { tap ->
                    val slot = size.width / months.size.toFloat()
                    selected = (tap.x / slot).toInt().coerceIn(0, months.lastIndex)
                }
            },
    ) {
        val slot = size.width / months.size
        val barWidth = slot * 0.62f
        val chartHeight = size.height
        for (i in 1..3) {
            val y = chartHeight * i / 4f
            drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        }
        months.forEachIndexed { index, m ->
            val x = slot * index + (slot - barWidth) / 2
            var top = chartHeight
            val alpha = if (index == selected) 1f else 0.55f
            ExpenseCategory.entries.forEach { cat ->
                val value = m.byCategory[cat] ?: 0
                if (value > 0) {
                    val h = chartHeight * value / max * grow.value
                    top -= h
                    drawRoundRect(colors.getValue(cat), Offset(x, top), Size(barWidth, h), CornerRadius(6f), alpha = alpha)
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth()) {
        months.forEachIndexed { index, m ->
            Text(
                m.month.month.getDisplayName(TextStyle.NARROW, Format.colombia).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = if (index == selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}
