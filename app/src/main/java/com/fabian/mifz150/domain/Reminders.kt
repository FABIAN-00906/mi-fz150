package com.fabian.mifz150.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class DueState { NO_INTERVAL, NEVER_DONE, OK, SOON, OVERDUE }

data class LastService(val date: LocalDate, val odometerKm: Int?)

data class Reminder(
    val type: MaintenanceType,
    val state: DueState,
    /** 0 = recién hecho, 1 = toca hacerlo ya. Puede pasar de 1 si está vencido. */
    val progress: Float,
    val last: LastService?,
    val remainingKm: Int?,
    val remainingDays: Long?,
) {
    val needsAttention: Boolean get() = state == DueState.SOON || state == DueState.OVERDUE
}

object ReminderCalculator {
    /** A partir de este porcentaje del intervalo se avisa que "ya casi toca". */
    const val SOON_THRESHOLD = 0.85f

    fun evaluate(
        type: MaintenanceType,
        interval: ServiceInterval,
        last: LastService?,
        currentKm: Int,
        today: LocalDate,
    ): Reminder {
        if (interval.isEmpty) {
            return Reminder(type, DueState.NO_INTERVAL, 0f, last, null, null)
        }
        if (last == null) {
            return Reminder(type, DueState.NEVER_DONE, 1f, null, null, null)
        }

        val kmUsed = last.odometerKm?.let { (currentKm - it).coerceAtLeast(0) }
        val daysUsed = ChronoUnit.DAYS.between(last.date, today).coerceAtLeast(0)

        val kmProgress = if (interval.km != null && kmUsed != null) kmUsed.toFloat() / interval.km else null
        val dayProgress = interval.days?.let { daysUsed.toFloat() / it }
        val progress = listOfNotNull(kmProgress, dayProgress).maxOrNull() ?: 0f

        val state = when {
            progress >= 1f -> DueState.OVERDUE
            progress >= SOON_THRESHOLD -> DueState.SOON
            else -> DueState.OK
        }
        return Reminder(
            type = type,
            state = state,
            progress = progress,
            last = last,
            remainingKm = if (interval.km != null && kmUsed != null) interval.km - kmUsed else null,
            remainingDays = interval.days?.let { it - daysUsed },
        )
    }

    /** Ordena primero lo más urgente. */
    fun mostUrgentFirst(reminders: List<Reminder>): List<Reminder> =
        reminders.filter { it.state != DueState.NO_INTERVAL }
            .sortedWith(compareBy<Reminder> { stateRank(it.state) }.thenByDescending { it.progress })

    private fun stateRank(state: DueState) = when (state) {
        DueState.OVERDUE -> 0
        DueState.SOON -> 1
        DueState.NEVER_DONE -> 2
        DueState.OK -> 3
        DueState.NO_INTERVAL -> 4
    }
}
