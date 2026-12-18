package com.fabian.mifz150.ui

import com.fabian.mifz150.ui.garage.MotoForm
import com.fabian.mifz150.ui.garage.RiderForm
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class FormsTest {
    @Test
    fun `placa de moto colombiana`() {
        assertThat(MotoForm(plate = "abc12d").plateError).isNull()
        assertThat(MotoForm(plate = "ABC 12D").normalizedPlate).isEqualTo("ABC12D")
        assertThat(MotoForm(plate = "ABC123").plateError).isNotNull()
        assertThat(MotoForm(plate = "").plateError).isNull()
    }

    @Test
    fun `la moto conserva lo que no se edita`() {
        val entity = MotoForm(plate = "xyz98e", odometerKm = "15200", color = " Azul ").toEntity()
        assertThat(entity.plate).isEqualTo("XYZ98E")
        assertThat(entity.odometerKm).isEqualTo(15_200)
        assertThat(entity.color).isEqualTo("Azul")
        assertThat(entity.line).isEqualTo("FZ 150 2.0")
        assertThat(entity.modelYear).isEqualTo(2020)
        assertThat(entity.displacementCc).isEqualTo(149)
    }

    @Test
    fun `el dueno necesita nombre y limpia vacios`() {
        assertThat(RiderForm().isValid).isFalse()
        val rider = RiderForm(name = "  Fabián  ", phone = " ").toEntity()
        assertThat(rider.name).isEqualTo("Fabián")
        assertThat(rider.phone).isNull()
        assertThat(RiderForm.from(rider).toEntity()).isEqualTo(rider)
    }
}
