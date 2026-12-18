package com.fabian.mifz150.notifications

import com.fabian.mifz150.domain.LastService
import com.fabian.mifz150.domain.MaintenanceType
import com.fabian.mifz150.domain.ReminderCalculator
import com.fabian.mifz150.domain.ServiceInterval
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class NotificationPlannerTest {
    private val today = LocalDate.of(2026, 12, 18)

    private val overdueOil = ReminderCalculator.evaluate(
        MaintenanceType.OIL_CHANGE, ServiceInterval(1_500, 90), LastService(today.minusDays(10), 10_000), 11_700, today,
    )
    private val okChain = ReminderCalculator.evaluate(
        MaintenanceType.CHAIN_TENSION, ServiceInterval(500, 15), LastService(today, 11_700), 11_700, today,
    )
    private val neverSpark = ReminderCalculator.evaluate(
        MaintenanceType.SPARK_PLUG, ServiceInterval(8_000, null), null, 11_700, today,
    )

    private fun plan(
        reminders: List<com.fabian.mifz150.domain.Reminder> = emptyList(),
        expiring: List<ExpiringItem> = emptyList(),
        odometerUpdatedOn: LocalDate? = today,
        signature: String? = null,
        notifiedOn: LocalDate? = null,
    ) = NotificationPlanner.plan(reminders, expiring, odometerUpdatedOn, today, signature, notifiedOn)

    @Test
    fun `avisa lo vencido y no lo que nunca se ha registrado`() {
        val result = plan(listOf(overdueOil, okChain, neverSpark))
        assertThat(result).hasSize(1)
        assertThat(result.single().id).isEqualTo(NotificationPlanner.ID_MAINTENANCE)
        assertThat(result.single().text).contains("cambio de aceite")
        assertThat(result.single().text).doesNotContain("bujía")
    }

    @Test
    fun `no repite el mismo aviso de mantenimiento antes de tres dias`() {
        val reminders = listOf(overdueOil)
        val signature = NotificationPlanner.maintenanceSignature(reminders)
        assertThat(plan(reminders, signature = signature, notifiedOn = today.minusDays(1))).isEmpty()
        assertThat(plan(reminders, signature = signature, notifiedOn = today.minusDays(3))).hasSize(1)
        assertThat(plan(reminders, signature = "otra", notifiedOn = today.minusDays(1))).hasSize(1)
    }

    @Test
    fun `papeles avisan solo en los dias clave`() {
        val soat = { days: Long -> listOf(ExpiringItem("soat", "El SOAT", today.plusDays(days))) }
        assertThat(plan(expiring = soat(30))).hasSize(1)
        assertThat(plan(expiring = soat(29))).isEmpty()
        assertThat(plan(expiring = soat(7))).hasSize(1)
        assertThat(plan(expiring = soat(0)).single().text).contains("vence hoy")
        assertThat(plan(expiring = soat(-1)).single().title).isEqualTo("Papeles vencidos")
        assertThat(plan(expiring = soat(-2))).isEmpty()
        assertThat(plan(expiring = soat(-8))).hasSize(1)
    }

    @Test
    fun `pregunta el kilometraje cada semana sin actualizar`() {
        assertThat(plan(odometerUpdatedOn = today.minusDays(6))).isEmpty()
        assertThat(plan(odometerUpdatedOn = today.minusDays(7)).single().id).isEqualTo(NotificationPlanner.ID_ODOMETER)
        assertThat(plan(odometerUpdatedOn = today.minusDays(8))).isEmpty()
        assertThat(plan(odometerUpdatedOn = today.minusDays(14))).hasSize(1)
    }

    @Test
    fun `un solo pendiente ofrece el boton de ya lo hice`() {
        assertThat(plan(listOf(overdueOil, okChain)).single().doneType).isEqualTo(MaintenanceType.OIL_CHANGE)
        val soonChain = ReminderCalculator.evaluate(
            MaintenanceType.CHAIN_TENSION, ServiceInterval(500, 15), LastService(today.minusDays(14), 11_700), 11_700, today,
        )
        assertThat(plan(listOf(overdueOil, soonChain)).single().doneType).isNull()
    }

    @Test
    fun `el recordatorio de kilometraje deja escribirlo desde la notificacion`() {
        val nudge = plan(odometerUpdatedOn = today.minusDays(NotificationPlanner.ODOMETER_NUDGE_DAYS)).single()
        assertThat(nudge.id).isEqualTo(NotificationPlanner.ID_ODOMETER)
        assertThat(nudge.asksOdometer).isTrue()
        assertThat(nudge.doneType).isNull()
    }
}
