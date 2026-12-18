package com.fabian.mifz150.notifications

import com.fabian.mifz150.domain.DueState
import com.fabian.mifz150.domain.ExpiryCalculator
import com.fabian.mifz150.domain.ExpiryState
import com.fabian.mifz150.domain.MaintenanceType
import com.fabian.mifz150.domain.Reminder
import com.fabian.mifz150.util.Format
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * [doneType]: si el aviso es de un solo mantenimiento, se ofrece el botón "Ya lo hice".
 * [asksOdometer]: el aviso permite escribir el kilometraje desde la notificación.
 */
data class PlannedNotification(
    val id: Int,
    val title: String,
    val text: String,
    val doneType: MaintenanceType? = null,
    val asksOdometer: Boolean = false,
)

/** Algo que vence: SOAT, tecnomecánica, licencia de conducción, etc. */
data class ExpiringItem(val key: String, val label: String, val expiresOn: LocalDate)

/**
 * Decide qué notificaciones mostrar hoy. Es lógica pura para poder probarla:
 * el worker solo la llama una vez al día y publica lo que devuelva.
 */
object NotificationPlanner {
    const val ID_MAINTENANCE = 100
    const val ID_ODOMETER = 200
    private const val ID_EXPIRY_BASE = 1_000

    /** Días antes del vencimiento en los que se avisa. */
    val expiryMilestones = setOf(30L, 15L, 7L, 3L, 1L, 0L)

    /** Cada cuántos días se repite el aviso de mantenimientos si nada cambió. */
    const val MAINTENANCE_REPEAT_DAYS = 3L

    /** Cada cuántos días sin actualizar el kilometraje se pregunta por él. */
    const val ODOMETER_NUDGE_DAYS = 7L

    fun plan(
        reminders: List<Reminder>,
        expiring: List<ExpiringItem>,
        odometerUpdatedOn: LocalDate?,
        today: LocalDate,
        lastMaintenanceSignature: String?,
        lastMaintenanceNotifiedOn: LocalDate?,
    ): List<PlannedNotification> = buildList {
        maintenance(reminders, today, lastMaintenanceSignature, lastMaintenanceNotifiedOn)?.let(::add)
        expiring.mapNotNullTo(this) { expiry(it, today) }
        odometer(odometerUpdatedOn, today)?.let(::add)
    }

    fun maintenanceSignature(reminders: List<Reminder>): String =
        reminders.filter { it.state == DueState.OVERDUE || it.state == DueState.SOON }
            .sortedBy { it.type.ordinal }
            .joinToString(",") { "${it.type.name}:${it.state.name}" }

    private fun maintenance(
        reminders: List<Reminder>,
        today: LocalDate,
        lastSignature: String?,
        lastNotifiedOn: LocalDate?,
    ): PlannedNotification? {
        val overdue = reminders.filter { it.state == DueState.OVERDUE }
        val soon = reminders.filter { it.state == DueState.SOON }
        if (overdue.isEmpty() && soon.isEmpty()) return null

        val signature = maintenanceSignature(reminders)
        val daysSinceLast = lastNotifiedOn?.let { ChronoUnit.DAYS.between(it, today) }
        val changed = signature != lastSignature
        if (!changed && daysSinceLast != null && daysSinceLast < MAINTENANCE_REPEAT_DAYS) return null

        val title = when {
            overdue.isNotEmpty() -> "Tu FZ necesita atención"
            else -> "Ya casi toca mantenimiento"
        }
        val parts = buildList {
            if (overdue.isNotEmpty()) add("Ya toca: " + overdue.joinToString(", ") { it.type.label.lowercase() })
            if (soon.isNotEmpty()) add("Pronto: " + soon.joinToString(", ") { it.type.label.lowercase() })
        }
        val attention = overdue + soon
        return PlannedNotification(
            ID_MAINTENANCE,
            title,
            parts.joinToString(". "),
            doneType = attention.singleOrNull()?.type,
        )
    }

    private fun expiry(item: ExpiringItem, today: LocalDate): PlannedNotification? {
        val status = ExpiryCalculator.evaluate(item.expiresOn, today)
        val days = status.daysLeft ?: return null
        val shouldNotify = when (status.state) {
            ExpiryState.EXPIRING_SOON -> days in expiryMilestones
            ExpiryState.EXPIRED -> (-days) % 7 == 1L
            else -> false
        }
        if (!shouldNotify) return null
        val text = when {
            days > 0 -> "${item.label} vence ${Format.relativeDays(days)} (${Format.date(item.expiresOn)})."
            days == 0L -> "${item.label} vence hoy. ¡No salgas sin renovarlo!"
            else -> "${item.label} está vencido desde el ${Format.date(item.expiresOn)}."
        }
        val title = if (days < 0) "Papeles vencidos" else "Se te vencen los papeles"
        return PlannedNotification(ID_EXPIRY_BASE + (item.key.hashCode() and 0xFFFF), title, text)
    }

    private fun odometer(updatedOn: LocalDate?, today: LocalDate): PlannedNotification? {
        if (updatedOn == null) return null
        val days = ChronoUnit.DAYS.between(updatedOn, today)
        if (days < ODOMETER_NUDGE_DAYS || days % ODOMETER_NUDGE_DAYS != 0L) return null
        return PlannedNotification(
            ID_ODOMETER,
            "¿Cuánto marca el tablero?",
            "Hace $days días no actualizas el kilometraje. Así te aviso a tiempo del aceite y la cadena.",
            asksOdometer = true,
        )
    }
}
