package com.fabian.mifz150.ui.moto

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Path
import com.fabian.mifz150.domain.MotoPart
import kotlin.math.cos
import kotlin.math.sin

/**
 * Silueta lateral de una FZ 150 2.0 mirando a la derecha, en un lienzo virtual de
 * [WIDTH] x [HEIGHT]. Las piezas se agrupan por [MotoPart] para poder resaltarlas.
 */
object MotoBlueprint {
    const val WIDTH = 1000f
    const val HEIGHT = 600f
    const val GROUND_Y = 545f

    val rearHub = Offset(235f, 430f)
    val frontHub = Offset(785f, 430f)
    const val TIRE_RADIUS = 112f
    const val RIM_RADIUS = 82f

    data class Hotspot(val part: MotoPart, val center: Offset, val radius: Float, val zoom: Float)

    val hotspots: List<Hotspot> = listOf(
        Hotspot(MotoPart.FRONT_WHEEL, frontHub, 118f, 1.9f),
        Hotspot(MotoPart.REAR_WHEEL, rearHub, 118f, 1.9f),
        Hotspot(MotoPart.ENGINE, Offset(540f, 372f), 78f, 2.2f),
        Hotspot(MotoPart.CHAIN, Offset(350f, 425f), 42f, 2.6f),
        Hotspot(MotoPart.BATTERY, Offset(410f, 305f), 42f, 2.8f),
        Hotspot(MotoPart.TANK, Offset(590f, 228f), 70f, 2.2f),
        Hotspot(MotoPart.FRONT_END, Offset(742f, 330f), 42f, 2.5f),
        Hotspot(MotoPart.LIGHTS, Offset(742f, 250f), 38f, 2.8f),
    )

    /** La zona tocada: la más cercana en proporción a su tamaño, para que las pequeñas ganen. */
    fun hitTest(point: Offset): MotoPart? = hotspots
        .map { it to (point - it.center).getDistance() / it.radius }
        .filter { (_, ratio) -> ratio <= 1f }
        .minByOrNull { (_, ratio) -> ratio }
        ?.first?.part

    fun hotspot(part: MotoPart): Hotspot? = hotspots.firstOrNull { it.part == part }

    /** Trazos de cada parte. Los que no son de ninguna parte van en [structure]. */
    val parts: Map<MotoPart, List<Path>> by lazy {
        mapOf(
            MotoPart.FRONT_WHEEL to wheel(frontHub, withDisc = true),
            MotoPart.REAR_WHEEL to wheel(rearHub, withDisc = false),
            MotoPart.ENGINE to engine(),
            MotoPart.CHAIN to chain(),
            MotoPart.TANK to tank(),
            MotoPart.FRONT_END to frontEnd(),
            MotoPart.LIGHTS to lights(),
        )
    }

    /** Piezas ocultas que se dibujan punteadas (la batería va debajo del sillín). */
    val hiddenParts: Map<MotoPart, List<Path>> by lazy { mapOf(MotoPart.BATTERY to battery()) }

    /** Rayos de los rines, aparte para poder girarlos. */
    val spokes: Path by lazy { spokes(Offset.Zero) }

    val structure: List<Path> by lazy { structure() }

    private fun wheel(hub: Offset, withDisc: Boolean): List<Path> = buildList {
        add(circle(hub, TIRE_RADIUS))
        add(circle(hub, TIRE_RADIUS - 9f))
        add(circle(hub, RIM_RADIUS))
        add(circle(hub, 18f))
        if (withDisc) {
            add(circle(hub, 54f))
            add(circle(hub, 46f))
            // Mordaza del freno delantero, detrás de la barra.
            add(roundRect(Rect(hub.x - 52f, hub.y - 68f, hub.x - 18f, hub.y - 34f), 8f))
        } else {
            // Campana / freno trasero y tensor de cadena.
            add(circle(hub, 40f))
            add(roundRect(Rect(hub.x + 10f, hub.y - 8f, hub.x + 46f, hub.y + 8f), 6f))
        }
    }

    private fun spokes(hub: Offset): Path = Path().apply {
        // Rin de 5 radios dobles, típico de la FZ.
        repeat(5) { i ->
            val angle = Math.toRadians(i * 72.0 - 90.0)
            for (delta in listOf(-0.16, 0.16)) {
                val a = angle + delta
                moveTo(hub.x + (20f * cos(angle)).toFloat(), hub.y + (20f * sin(angle)).toFloat())
                lineTo(hub.x + ((RIM_RADIUS - 2f) * cos(a)).toFloat(), hub.y + ((RIM_RADIUS - 2f) * sin(a)).toFloat())
            }
        }
    }

    private fun engine(): List<Path> = listOf(
        // Cárter
        Path().apply {
            moveTo(470f, 300f); lineTo(588f, 300f); lineTo(612f, 342f); lineTo(602f, 418f)
            lineTo(548f, 446f); lineTo(472f, 432f); lineTo(452f, 372f); close()
        },
        // Cilindro inclinado hacia adelante, con aletas
        Path().apply {
            moveTo(560f, 302f); lineTo(640f, 268f); lineTo(670f, 332f); lineTo(606f, 358f); close()
            for (i in 1..4) {
                val t = i / 5f
                moveTo(lerp(560f, 640f, t), lerp(302f, 268f, t))
                lineTo(lerp(606f, 670f, t), lerp(358f, 332f, t))
            }
        },
        circle(Offset(505f, 388f), 32f),
        circle(Offset(505f, 388f), 14f),
        // Pedal de cambios y estribo
        Path().apply { moveTo(430f, 432f); lineTo(478f, 432f); moveTo(468f, 432f); lineTo(500f, 452f) },
    )

    private fun chain(): List<Path> = listOf(
        circle(Offset(462f, 410f), 20f),
        circle(rearHub, 44f),
        Path().apply {
            moveTo(462f, 390f); lineTo(rearHub.x, rearHub.y - 44f)
            moveTo(462f, 430f); lineTo(rearHub.x, rearHub.y + 44f)
        },
    )

    private fun tank(): List<Path> = listOf(
        Path().apply {
            moveTo(470f, 236f)
            cubicTo(505f, 192f, 600f, 168f, 682f, 180f)
            lineTo(706f, 206f); lineTo(700f, 240f)
            cubicTo(660f, 268f, 600f, 284f, 540f, 290f)
            lineTo(472f, 282f); close()
        },
        // Carenaje lateral (shroud)
        Path().apply {
            moveTo(628f, 252f); lineTo(704f, 238f); lineTo(694f, 300f); lineTo(612f, 310f); close()
            moveTo(642f, 270f); lineTo(690f, 262f)
        },
        // Tapa de gasolina
        roundRect(Rect(560f, 184f, 600f, 196f), 6f),
    )

    private fun frontEnd(): List<Path> = listOf(
        // Barras telescópicas
        Path().apply {
            moveTo(702f, 214f); lineTo(778f, 424f)
            moveTo(716f, 208f); lineTo(792f, 420f)
            moveTo(735f, 270f); lineTo(752f, 270f)
        },
        // Manubrio y espejo
        Path().apply {
            moveTo(700f, 196f); lineTo(676f, 160f); lineTo(636f, 154f)
            moveTo(690f, 176f); lineTo(712f, 104f)
        },
        Path().apply { addOval(Rect(698f, 76f, 744f, 104f)) },
        // Guardabarro delantero
        Path().apply {
            moveTo(708f, 336f)
            cubicTo(740f, 296f, 830f, 296f, 868f, 352f)
        },
    )

    private fun lights(): List<Path> = listOf(
        // Farola angular
        Path().apply {
            moveTo(712f, 202f); lineTo(762f, 216f); lineTo(778f, 254f); lineTo(758f, 290f)
            lineTo(724f, 286f); lineTo(708f, 246f); close()
        },
        Path().apply { moveTo(728f, 226f); lineTo(760f, 236f); lineTo(764f, 262f); lineTo(732f, 258f); close() },
        // Stop y direccionales traseras
        Path().apply { moveTo(168f, 206f); lineTo(196f, 214f); lineTo(190f, 224f); lineTo(172f, 218f); close() },
        Path().apply { moveTo(214f, 300f); lineTo(184f, 296f) },
        circle(Offset(180f, 296f), 6f),
    )

    private fun battery(): List<Path> = listOf(
        roundRect(Rect(382f, 284f, 440f, 326f), 6f),
        Path().apply {
            moveTo(392f, 278f); lineTo(392f, 284f)
            moveTo(428f, 278f); lineTo(428f, 284f)
            moveTo(402f, 305f); lineTo(414f, 305f); moveTo(408f, 299f); lineTo(408f, 311f)
        },
    )

    private fun structure(): List<Path> = listOf(
        // Sillín partido
        Path().apply {
            moveTo(476f, 238f)
            cubicTo(440f, 242f, 404f, 254f, 378f, 256f)
            lineTo(364f, 244f)
            cubicTo(334f, 236f, 302f, 230f, 276f, 228f)
            lineTo(282f, 246f); lineTo(380f, 268f); lineTo(470f, 272f); close()
        },
        // Colín
        Path().apply {
            moveTo(380f, 270f); lineTo(252f, 262f); lineTo(164f, 206f); lineTo(282f, 232f)
        },
        // Guardabarro trasero y porta placa
        Path().apply { moveTo(252f, 262f); lineTo(214f, 300f) },
        roundRect(Rect(188f, 300f, 232f, 334f), 4f),
        // Chasis y subchasis
        Path().apply {
            moveTo(706f, 214f); lineTo(652f, 282f); lineTo(622f, 300f)
            moveTo(472f, 282f); lineTo(452f, 372f)
            moveTo(420f, 270f); lineTo(452f, 372f)
        },
        // Tijera (basculante)
        Path().apply {
            moveTo(456f, 372f); lineTo(rearHub.x + 4f, rearHub.y - 14f)
            moveTo(460f, 398f); lineTo(rearHub.x + 8f, rearHub.y + 12f)
        },
        circle(Offset(456f, 385f), 10f),
        // Monoamortiguador con resorte
        Path().apply {
            moveTo(398f, 276f)
            for (i in 0..7) {
                val t = i / 7f
                val x = lerp(400f, 426f, t) + if (i % 2 == 0) -9f else 9f
                lineTo(x, lerp(282f, 362f, t))
            }
            lineTo(428f, 372f)
        },
        // Exhosto
        Path().apply {
            moveTo(652f, 345f)
            cubicTo(646f, 420f, 602f, 466f, 520f, 466f)
            lineTo(456f, 456f)
        },
        Path().apply {
            moveTo(456f, 440f); lineTo(334f, 374f); lineTo(318f, 392f); lineTo(448f, 472f); close()
            moveTo(334f, 374f); lineTo(318f, 392f)
        },
    )

    private fun circle(center: Offset, radius: Float) = Path().apply {
        addOval(Rect(center = center, radius = radius))
    }

    private fun roundRect(rect: Rect, radius: Float) = Path().apply {
        addRoundRect(RoundRect(rect, CornerRadius(radius)))
    }

    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
}
