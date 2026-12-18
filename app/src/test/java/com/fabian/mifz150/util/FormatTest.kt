package com.fabian.mifz150.util

import com.fabian.mifz150.ui.components.ThousandsTransformation
import com.google.common.truth.Truth.assertThat
import androidx.compose.ui.text.AnnotatedString
import org.junit.Test
import java.time.LocalDate

class FormatTest {
    @Test
    fun `pesos colombianos con punto de miles`() {
        assertThat(Format.cop(279_000)).isEqualTo("$279.000")
        assertThat(Format.cop(1_250_000)).isEqualTo("$1.250.000")
        assertThat(Format.km(12_345)).isEqualTo("12.345 km")
    }

    @Test
    fun `fechas cortas en espanol`() {
        assertThat(Format.date(LocalDate.of(2026, 12, 18))).isEqualTo("18 dic 2026")
        assertThat(Format.monthYear(LocalDate.of(2026, 3, 1))).isEqualTo("Marzo 2026")
    }

    @Test
    fun `dias relativos`() {
        assertThat(Format.relativeDays(0)).isEqualTo("hoy")
        assertThat(Format.relativeDays(1)).isEqualTo("mañana")
        assertThat(Format.relativeDays(5)).isEqualTo("en 5 días")
        assertThat(Format.relativeDays(-3)).isEqualTo("hace 3 días")
    }

    @Test
    fun `solo digitos`() {
        assertThat(Format.digitsOnly("27a9.000", 12)).isEqualTo("279000")
        assertThat(Format.digitsOnly("1234567", 4)).isEqualTo("1234")
    }

    @Test
    fun `la transformacion de miles mantiene el cursor coherente`() {
        val result = ThousandsTransformation.filter(AnnotatedString("1279000"))
        assertThat(result.text.text).isEqualTo("1.279.000")
        val map = result.offsetMapping
        for (i in 0..7) {
            val transformed = map.originalToTransformed(i)
            assertThat(map.transformedToOriginal(transformed)).isEqualTo(i)
        }
        assertThat(map.originalToTransformed(7)).isEqualTo(9)
        assertThat(ThousandsTransformation.format("")).isEqualTo("")
        assertThat(ThousandsTransformation.format("500")).isEqualTo("500")
    }
}
