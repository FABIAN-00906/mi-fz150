package com.fabian.mifz150.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class FuelCalculatorTest {
    private val day = LocalDate.of(2026, 12, 1)
    private fun fill(km: Int, gallons: Double, cop: Long, full: Boolean = true, plusDays: Long = 0) =
        FuelFill(day.plusDays(plusDays), km, gallons, cop, full)

    @Test
    fun `sin datos no inventa consumo`() {
        val stats = FuelCalculator.stats(emptyList())
        assertThat(stats.averageKmPerGallon).isNull()
        assertThat(stats.costPerKm).isNull()
        assertThat(stats.totalSpent).isEqualTo(0)
    }

    @Test
    fun `una sola tanqueada no alcanza para medir`() {
        val stats = FuelCalculator.stats(listOf(fill(10_000, 3.0, 48_000)))
        assertThat(stats.segments).isEmpty()
        assertThat(stats.averagePricePerGallon).isEqualTo(16_000)
    }

    @Test
    fun `tanque lleno a tanque lleno suma las parciales del medio`() {
        val stats = FuelCalculator.stats(
            listOf(
                fill(10_000, 3.0, 48_000),
                fill(10_150, 1.0, 16_000, full = false, plusDays = 3),
                fill(10_300, 2.0, 32_000, plusDays = 6),
            ),
        )
        assertThat(stats.segments).hasSize(1)
        assertThat(stats.averageKmPerGallon).isWithin(0.01).of(100.0)
        // Los 48.000 de la primera no cuentan: se gastaron antes de medir.
        assertThat(stats.costPerKm).isWithin(0.01).of(48_000.0 / 300)
    }

    @Test
    fun `el ultimo tramo y el promedio se separan`() {
        val stats = FuelCalculator.stats(
            listOf(
                fill(10_000, 3.0, 48_000),
                fill(10_200, 2.0, 32_000, plusDays = 5),
                fill(10_500, 3.0, 48_000, plusDays = 10),
            ),
        )
        assertThat(stats.lastKmPerGallon).isWithin(0.01).of(100.0)
        assertThat(stats.averageKmPerGallon).isWithin(0.01).of(500.0 / 5)
        assertThat(stats.segments.first().kmPerGallon).isWithin(0.01).of(100.0)
    }

    @Test
    fun `el orden de entrada no importa`() {
        val fills = listOf(fill(10_300, 2.0, 32_000, plusDays = 6), fill(10_000, 3.0, 48_000))
        assertThat(FuelCalculator.stats(fills).averageKmPerGallon).isWithin(0.01).of(150.0)
    }
}
