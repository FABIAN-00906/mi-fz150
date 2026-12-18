package com.fabian.mifz150.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

data class OdometerReading(val date: LocalDate, val km: Int)

data class OdometerEstimate(
    /** Último kilometraje anotado de verdad. */
    val lastKnownKm: Int,
    val lastKnownOn: LocalDate?,
    /** Promedio de km por día, si hay datos suficientes. */
    val kmPerDay: Double?,
    /** Lo que probablemente marca hoy el tablero. Nunca es menor a [lastKnownKm]. */
    val estimatedKm: Int,
) {
    val isEstimated: Boolean get() = estimatedKm > lastKnownKm
}

/**
 * Estima el kilometraje de hoy con el ritmo de las últimas semanas, para que los avisos
 * de aceite y cadena no dependan de que se actualice el tablero a cada rato.
 */
object OdometerEstimator {
    const val WINDOW_DAYS = 120L
    const val MIN_SPAN_DAYS = 7L

    /** Si no se actualiza en mucho tiempo, no se inventa: se deja de estimar. */
    const val MAX_PROJECTION_DAYS = 45L

    fun estimate(readings: List<OdometerReading>, today: LocalDate): OdometerEstimate {
        val valid = readings.filter { !it.date.isAfter(today) }
        val last = valid.maxWithOrNull(compareBy<OdometerReading> { it.km }.thenBy { it.date })
            ?: return OdometerEstimate(0, null, null, 0)
        val lastDate = valid.filter { it.km == last.km }.maxOf { it.date }

        val window = valid.filter { ChronoUnit.DAYS.between(it.date, lastDate) <= WINDOW_DAYS }
        val first = window.minWithOrNull(compareBy<OdometerReading> { it.date }.thenBy { it.km })
        val span = first?.let { ChronoUnit.DAYS.between(it.date, lastDate) } ?: 0
        val kmPerDay = if (first != null && span >= MIN_SPAN_DAYS && last.km > first.km) {
            (last.km - first.km).toDouble() / span
        } else {
            null
        }

        val daysSince = ChronoUnit.DAYS.between(lastDate, today)
        val estimated = if (kmPerDay != null && daysSince in 1..MAX_PROJECTION_DAYS) {
            last.km + (kmPerDay * daysSince).roundToInt()
        } else {
            last.km
        }
        return OdometerEstimate(last.km, lastDate, kmPerDay, estimated)
    }
}
