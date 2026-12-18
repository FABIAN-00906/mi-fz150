package com.fabian.mifz150.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fabian.mifz150.domain.DueState
import com.fabian.mifz150.domain.Reminder
import com.fabian.mifz150.util.Format

object ReminderTexts {
    fun last(r: Reminder): String {
        val last = r.last ?: return "Sin registro todavía"
        return buildString {
            append("Última: ").append(Format.date(last.date))
            last.odometerKm?.let { append(" · ").append(Format.km(it)) }
        }
    }

    fun remaining(r: Reminder): String? = when (r.state) {
        DueState.NO_INTERVAL -> null
        DueState.NEVER_DONE -> "Registra la última vez para calcular"
        else -> listOfNotNull(
            r.remainingKm?.let { if (it >= 0) "faltan ${Format.km(it)}" else "te pasaste ${Format.km(-it)}" },
            r.remainingDays?.let { if (it >= 0) "toca ${Format.relativeDays(it)}" else "vencido ${Format.relativeDays(it)}" },
        ).joinToString(" · ").replaceFirstChar { it.uppercase() }
    }

    fun state(state: DueState): String = when (state) {
        DueState.OK -> "Al día"
        DueState.SOON -> "Ya casi"
        DueState.OVERDUE -> "¡Ya toca!"
        DueState.NEVER_DONE -> "Sin datos"
        DueState.NO_INTERVAL -> "Registro"
    }
}

@Composable
fun ReminderRow(reminder: Reminder, onAdd: () -> Unit, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val color = dueColor(reminder.state)
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(reminder.type.label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                StatusPill(ReminderTexts.state(reminder.state), color)
            }
            Text(
                ReminderTexts.last(reminder),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (reminder.state != DueState.NO_INTERVAL) {
                AnimatedProgressBar(if (reminder.state == DueState.NEVER_DONE) 0f else reminder.progress, color)
            }
            ReminderTexts.remaining(reminder)?.let {
                Text(it, style = MaterialTheme.typography.labelMedium, color = color)
            }
        }
        IconButton(onClick = onAdd) {
            Icon(Icons.Rounded.AddCircle, "Registrar ${reminder.type.label}", tint = MaterialTheme.colorScheme.primary)
        }
    }
}
