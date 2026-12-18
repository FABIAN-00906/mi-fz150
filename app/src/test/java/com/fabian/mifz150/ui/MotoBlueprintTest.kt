package com.fabian.mifz150.ui

import androidx.compose.ui.geometry.Offset
import com.fabian.mifz150.domain.MotoPart
import com.fabian.mifz150.ui.moto.MotoBlueprint
import com.fabian.mifz150.ui.moto.toVirtual
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class MotoBlueprintTest {
    @Test
    fun `tocar cada zona devuelve su parte`() {
        MotoBlueprint.hotspots.forEach { spot ->
            assertThat(MotoBlueprint.hitTest(spot.center)).isEqualTo(spot.part)
        }
    }

    @Test
    fun `la cadena gana aunque este dentro del area de la llanta trasera`() {
        assertThat(MotoBlueprint.hitTest(Offset(350f, 425f))).isEqualTo(MotoPart.CHAIN)
    }

    @Test
    fun `tocar fuera de la moto no selecciona nada`() {
        assertThat(MotoBlueprint.hitTest(Offset(20f, 20f))).isNull()
    }

    @Test
    fun `el centro de la pantalla es el foco de la camara`() {
        val focus = Offset(500f, 300f)
        assertThat(toVirtual(Offset(540f, 300f), 1080f, 600f, 1f, focus).x).isWithin(0.01f).of(500f)
        val zoomed = toVirtual(Offset(540f, 300f), 1080f, 600f, 2.5f, Offset(785f, 430f))
        assertThat(zoomed.x).isWithin(0.01f).of(785f)
        assertThat(zoomed.y).isWithin(0.01f).of(430f)
    }

    @Test
    fun `al girar la moto los toques siguen cayendo en su parte`() {
        listOf(-55f, MotoBlueprint.DEFAULT_YAW, 30f).forEach { yaw ->
            MotoBlueprint.hotspots.forEach { spot ->
                val onScreen = MotoBlueprint.project(spot.center, spot.z, yaw)
                assertThat(MotoBlueprint.hitTest(onScreen, yaw)).isEqualTo(spot.part)
            }
        }
    }

    @Test
    fun `la proyeccion gira sobre el eje y sube el lado lejano`() {
        val pivot = Offset(MotoBlueprint.PIVOT_X, 300f)
        assertThat(MotoBlueprint.project(pivot, 0f, 40f)).isEqualTo(pivot)
        val far = MotoBlueprint.project(pivot, 50f, 0f)
        assertThat(far.y).isLessThan(300f)
        val front = MotoBlueprint.project(MotoBlueprint.frontHub, 0f, 45f)
        assertThat(front.x).isLessThan(MotoBlueprint.frontHub.x)
    }

    @Test
    fun `todas las partes con zona tienen dibujo`() {
        MotoBlueprint.hotspots.forEach { spot ->
            val drawn = MotoBlueprint.parts[spot.part] ?: MotoBlueprint.hiddenParts[spot.part]
            assertThat(drawn).isNotEmpty()
        }
    }
}
