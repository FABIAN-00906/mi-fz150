package com.fabian.mifz150.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class OdometerEstimatorTest {
    private val today = LocalDate.of(2026, 12, 18)
    private fun at(daysAgo: Long, km: Int) = OdometerReading(today.minusDays(daysAgo), km)

    @Test
    fun `sin lecturas el estimado es cero`() {
        val e = OdometerEstimator.estimate(emptyList(), today)
        assertThat(e.estimatedKm).isEqualTo(0)
        assertThat(e.kmPerDay).isNull()
    }

    @Test
    fun `proyecta con el ritmo de las ultimas semanas`() {
        val e = OdometerEstimator.estimate(listOf(at(40, 10_000), at(10, 10_900)), today)
        assertThat(e.kmPerDay).isWithin(0.01).of(30.0)
        assertThat(e.lastKnownKm).isEqualTo(10_900)
        assertThat(e.estimatedKm).isEqualTo(11_200)
        assertThat(e.isEstimated).isTrue()
    }

    @Test
    fun `con pocos dias de historia no estima`() {
        val e = OdometerEstimator.estimate(listOf(at(5, 10_000), at(2, 10_100)), today)
        assertThat(e.kmPerDay).isNull()
        assertThat(e.estimatedKm).isEqualTo(10_100)
    }

    @Test
    fun `si lleva mucho sin actualizar deja de inventar`() {
        val e = OdometerEstimator.estimate(listOf(at(100, 10_000), at(60, 11_200)), today)
        assertThat(e.estimatedKm).isEqualTo(11_200)
        assertThat(e.isEstimated).isFalse()
    }

    @Test
    fun `ignora lecturas viejas fuera de la ventana y del futuro`() {
        val e = OdometerEstimator.estimate(
            listOf(at(400, 1_000), at(30, 10_000), at(10, 10_400), OdometerReading(today.plusDays(3), 99_999)),
            today,
        )
        assertThat(e.kmPerDay).isWithin(0.01).of(20.0)
        assertThat(e.estimatedKm).isEqualTo(10_600)
    }
}
