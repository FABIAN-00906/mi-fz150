package com.fabian.mifz150.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class MotoLookTest {
    @Test
    fun `reconoce el color de la tarjeta de propiedad`() {
        assertThat(MotoPaint.fromColorName("Azul")).isEqualTo(MotoPaint.BLUE)
        assertThat(MotoPaint.fromColorName("NEGRO MATE")).isEqualTo(MotoPaint.BLACK)
        assertThat(MotoPaint.fromColorName("gris plata")).isEqualTo(MotoPaint.GRAY)
        assertThat(MotoPaint.fromColorName("morado")).isNull()
        assertThat(MotoPaint.fromColorName(null)).isNull()
    }

    @Test
    fun `la pintura escogida manda sobre el color anotado`() {
        assertThat(MotoLook().paintFor("Rojo")).isEqualTo(MotoPaint.RED)
        assertThat(MotoLook(paint = MotoPaint.WHITE).paintFor("Rojo")).isEqualTo(MotoPaint.WHITE)
        assertThat(MotoLook().paintFor(null)).isEqualTo(MotoPaint.BLUE)
    }

    @Test
    fun `cambiar de pintura da la vuelta completa`() {
        var paint = MotoPaint.BLUE
        repeat(MotoPaint.entries.size) { paint = paint.next }
        assertThat(paint).isEqualTo(MotoPaint.BLUE)
    }
}
