package com.fabian.mifz150.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class ReminderCalculatorTest {
    private val today = LocalDate.of(2026, 12, 18)
    private val oil = ServiceInterval(km = 1_500, days = 90)

    @Test
    fun `sin intervalo solo es registro`() {
        val r = ReminderCalculator.evaluate(MaintenanceType.ENGINE_WORK, ServiceInterval(null, null), null, 10_000, today)
        assertThat(r.state).isEqualTo(DueState.NO_INTERVAL)
    }

    @Test
    fun `sin registro previo queda pendiente de datos`() {
        val r = ReminderCalculator.evaluate(MaintenanceType.OIL_CHANGE, oil, null, 10_000, today)
        assertThat(r.state).isEqualTo(DueState.NEVER_DONE)
        assertThat(r.remainingKm).isNull()
    }

    @Test
    fun `aceite recien cambiado esta al dia`() {
        val last = LastService(today.minusDays(5), 10_000)
        val r = ReminderCalculator.evaluate(MaintenanceType.OIL_CHANGE, oil, last, 10_300, today)
        assertThat(r.state).isEqualTo(DueState.OK)
        assertThat(r.remainingKm).isEqualTo(1_200)
        assertThat(r.remainingDays).isEqualTo(85)
        assertThat(r.progress).isWithin(0.001f).of(0.2f)
    }

    @Test
    fun `al 85 por ciento de los kilometros avisa que ya casi`() {
        val last = LastService(today.minusDays(10), 10_000)
        val r = ReminderCalculator.evaluate(MaintenanceType.OIL_CHANGE, oil, last, 11_300, today)
        assertThat(r.state).isEqualTo(DueState.SOON)
    }

    @Test
    fun `pasado de kilometros esta vencido y reporta el exceso`() {
        val last = LastService(today.minusDays(10), 10_000)
        val r = ReminderCalculator.evaluate(MaintenanceType.OIL_CHANGE, oil, last, 11_620, today)
        assertThat(r.state).isEqualTo(DueState.OVERDUE)
        assertThat(r.remainingKm).isEqualTo(-120)
    }

    @Test
    fun `manda el limite que llegue primero, aqui los dias`() {
        val last = LastService(today.minusDays(95), 10_000)
        val r = ReminderCalculator.evaluate(MaintenanceType.OIL_CHANGE, oil, last, 10_100, today)
        assertThat(r.state).isEqualTo(DueState.OVERDUE)
        assertThat(r.remainingDays).isEqualTo(-5)
    }

    @Test
    fun `registro sin kilometraje usa solo los dias`() {
        val last = LastService(today.minusDays(3), null)
        val r = ReminderCalculator.evaluate(MaintenanceType.CHAIN_TENSION, ServiceInterval(500, 15), last, 50_000, today)
        assertThat(r.state).isEqualTo(DueState.OK)
        assertThat(r.remainingKm).isNull()
        assertThat(r.remainingDays).isEqualTo(12)
    }

    @Test
    fun `odometro menor al del registro no da progreso negativo`() {
        val last = LastService(today, 10_000)
        val r = ReminderCalculator.evaluate(MaintenanceType.OIL_CHANGE, oil, last, 9_000, today)
        assertThat(r.progress).isEqualTo(0f)
        assertThat(r.state).isEqualTo(DueState.OK)
    }

    @Test
    fun `ordena lo vencido primero y deja por fuera lo que no tiene intervalo`() {
        val list = listOf(
            ReminderCalculator.evaluate(MaintenanceType.ENGINE_WORK, ServiceInterval(null, null), null, 0, today),
            ReminderCalculator.evaluate(MaintenanceType.OIL_CHANGE, oil, LastService(today, 0), 100, today),
            ReminderCalculator.evaluate(MaintenanceType.CHAIN_TENSION, ServiceInterval(500, 15), LastService(today, 0), 900, today),
            ReminderCalculator.evaluate(MaintenanceType.SPARK_PLUG, ServiceInterval(8_000, null), null, 0, today),
        )
        val sorted = ReminderCalculator.mostUrgentFirst(list).map { it.type }
        assertThat(sorted).containsExactly(
            MaintenanceType.CHAIN_TENSION,
            MaintenanceType.SPARK_PLUG,
            MaintenanceType.OIL_CHANGE,
        ).inOrder()
    }

    @Test
    fun `cada parte tocable tiene al menos un mantenimiento`() {
        MotoPart.entries.forEach { part ->
            assertThat(MaintenanceType.forPart(part)).isNotEmpty()
        }
    }
}
