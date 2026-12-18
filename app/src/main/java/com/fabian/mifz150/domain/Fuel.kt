package com.fabian.mifz150.domain

import java.time.LocalDate

/** Una tanqueada, sin depender de Room. */
data class FuelFill(
    val date: LocalDate,
    val odometerKm: Int,
    val gallons: Double,
    val totalCop: Long,
    val fullTank: Boolean,
)

/** Consumo medido entre dos tanqueadas con tanque lleno. */
data class FuelSegment(val from: FuelFill, val to: FuelFill, val km: Int, val gallons: Double) {
    val kmPerGallon: Double get() = km / gallons
}

data class FuelStats(
    val segments: List<FuelSegment>,
    val averageKmPerGallon: Double?,
    val lastKmPerGallon: Double?,
    val averagePricePerGallon: Long?,
    val totalSpent: Long,
    val totalGallons: Double,
    /** Pesos de gasolina por cada kilómetro rodado entre la primera y la última tanqueada. */
    val costPerKm: Double?,
)

object FuelCalculator {

    /**
     * Método de tanque lleno: entre dos llenadas, los km recorridos se dividen por todos los
     * galones echados después de la primera (incluida la segunda y las parciales del medio).
     */
    fun stats(fills: List<FuelFill>): FuelStats {
        val sorted = fills.sortedWith(compareBy<FuelFill> { it.odometerKm }.thenBy { it.date })
        val segments = mutableListOf<FuelSegment>()
        var lastFull: FuelFill? = null
        var gallonsSince = 0.0
        for (fill in sorted) {
            val start = lastFull
            if (start != null) gallonsSince += fill.gallons
            if (fill.fullTank) {
                if (start != null && gallonsSince > 0 && fill.odometerKm > start.odometerKm) {
                    segments += FuelSegment(start, fill, fill.odometerKm - start.odometerKm, gallonsSince)
                }
                lastFull = fill
                gallonsSince = 0.0
            }
        }
        val segmentKm = segments.sumOf { it.km }
        val segmentGallons = segments.sumOf { it.gallons }
        val totalGallons = sorted.sumOf { it.gallons }
        val totalSpent = sorted.sumOf { it.totalCop }

        // El dinero de la primera tanqueada se gastó en km que no medimos, por eso no cuenta.
        val costPerKm = if (sorted.size >= 2) {
            val km = sorted.last().odometerKm - sorted.first().odometerKm
            if (km > 0) (totalSpent - sorted.first().totalCop).toDouble() / km else null
        } else {
            null
        }

        return FuelStats(
            segments = segments,
            averageKmPerGallon = if (segmentGallons > 0) segmentKm / segmentGallons else null,
            lastKmPerGallon = segments.lastOrNull()?.kmPerGallon,
            averagePricePerGallon = if (totalGallons > 0) (totalSpent / totalGallons).toLong() else null,
            totalSpent = totalSpent,
            totalGallons = totalGallons,
            costPerKm = costPerKm,
        )
    }
}
