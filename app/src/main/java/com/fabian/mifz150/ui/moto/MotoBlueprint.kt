package com.fabian.mifz150.ui.moto

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import com.fabian.mifz150.domain.MotoPart
import kotlin.math.cos
import kotlin.math.sin

/**
 * Modelo de alambre de una FZ 150 2.0 mirando a la derecha, en un lienzo virtual de
 * [WIDTH] x [HEIGHT]. Cada pieza es un trazo lateral con un ancho ([Piece.depth]): se
 * dibuja a cada lado de la moto y se une con aristas, lo que da el volumen al girarla.
 */
object MotoBlueprint {
    const val WIDTH = 1000f
    const val HEIGHT = 600f
    const val GROUND_Y = 545f

    /** Eje vertical sobre el que gira la moto (entre las dos llantas). */
    const val PIVOT_X = 510f

    /** Cuánto sube el lado lejano: la cámara mira un poco desde arriba. */
    const val PITCH = 0.22f

    /** Giro con el que arranca la vista: tres cuartos de frente, mostrando la farola. */
    const val DEFAULT_YAW = 24f
    const val MAX_YAW = 55f

    val rearHub = Offset(235f, 430f)
    val frontHub = Offset(785f, 430f)
    const val TIRE_RADIUS = 112f
    const val RIM_RADIUS = 82f

    /** Puntos de la moto que se usan para efectos (farola, stop, salida del exhosto). */
    val headlightTip = Offset(774f, 244f)
    val tailLight = Offset(180f, 214f)
    val exhaustTip = Offset(318f, 392f)
    /** El exhosto va al lado derecho, el que da a la cámara en la vista lateral. */
    const val EXHAUST_Z = -62f

    enum class Side { BOTH, NEAR, FAR }

    /** Material de cada pieza en el modo realista. */
    enum class Mat { PAINT, DARK, METAL, RUBBER, SEAT, LENS, TAIL_LENS, AMBER, PLATE }

    /** Vistas rápidas de la cámara: giro y qué tanto se mira desde arriba. */
    enum class CameraView(val label: String, val yaw: Float, val pitch: Float) {
        THREE_QUARTERS("Tres cuartos", DEFAULT_YAW, PITCH),
        SIDE("Lateral", 0f, 0.1f),
        FRONT("De frente", 62f, 0.26f),
        LEFT("Lado izquierdo", -160f, 0.22f),
        BACK("De atrás", -118f, 0.28f),
        TOP("Desde arriba", 34f, 0.62f),
        ;

        val next: CameraView get() = entries[(ordinal + 1) % entries.size]
    }

    /**
     * @param depth medio ancho de la pieza; 0 = va en el centro de la moto.
     * @param anchors puntos donde se dibuja la arista que une los dos lados.
     * @param solid se rellena con un brillo suave (tanque, motor, sillín...).
     * @param side lado donde va cuando solo está en uno (la cadena a la izquierda, lejos; el exhosto a la derecha, cerca).
     * @param material color y brillo en el modo realista.
     * @param tube grosor del trazo en el modo realista cuando no es sólida (tubos, cables, llantas).
     * @param blinker es una direccional: titila con las luces de parqueo.
     * @param across si es sólida, si es un solo cuerpo de lado a lado (tanque) o una pieza a cada lado (espejos).
     */
    data class Piece(
        val path: Path,
        val depth: Float = 0f,
        val anchors: List<Offset> = emptyList(),
        val solid: Boolean = false,
        val side: Side = Side.BOTH,
        val material: Mat = Mat.DARK,
        val tube: Float = 6f,
        val blinker: Boolean = false,
        val across: Boolean = true,
    ) {
        /** Caja de la pieza (se calcula una vez: se usa en cada cuadro). */
        val bounds: Rect by lazy { path.getBounds() }

        /** Centro de la pieza, para ordenar qué se pinta encima al girar. */
        val center: Offset get() = bounds.center

        /** Las capas (z) en que se dibuja. Negativo = el lado que da a la cámara. */
        val layers: List<Float>
            get() = when {
                depth == 0f -> listOf(0f)
                side == Side.NEAR -> listOf(-depth)
                side == Side.FAR -> listOf(depth)
                else -> listOf(depth, -depth)
            }
    }

    data class Hotspot(val part: MotoPart, val center: Offset, val radius: Float, val zoom: Float, val z: Float = 0f)

    val hotspots: List<Hotspot> = listOf(
        Hotspot(MotoPart.FRONT_WHEEL, frontHub, 118f, 1.9f),
        Hotspot(MotoPart.REAR_WHEEL, rearHub, 118f, 1.9f),
        Hotspot(MotoPart.ENGINE, Offset(540f, 372f), 78f, 2.2f),
        Hotspot(MotoPart.CHAIN, Offset(350f, 425f), 42f, 2.6f, z = 40f),
        Hotspot(MotoPart.BATTERY, Offset(410f, 305f), 42f, 2.8f),
        Hotspot(MotoPart.TANK, Offset(590f, 228f), 70f, 2.2f),
        Hotspot(MotoPart.FRONT_END, Offset(742f, 330f), 42f, 2.5f),
        Hotspot(MotoPart.LIGHTS, Offset(742f, 250f), 38f, 2.8f),
        Hotspot(MotoPart.EXHAUST, Offset(400f, 418f), 40f, 2.5f, z = EXHAUST_Z),
    )

    /** Dónde queda un punto de la moto (con su lado z) en el dibujo, según el giro. */
    fun project(point: Offset, z: Float, yawDegrees: Float, pitch: Float = PITCH): Offset {
        val yaw = Math.toRadians(yawDegrees.toDouble())
        return Offset(
            PIVOT_X + (point.x - PIVOT_X) * cos(yaw).toFloat() + z * sin(yaw).toFloat(),
            point.y - z * pitch,
        )
    }

    /**
     * Qué tan lejos de la cámara queda un punto (mayor = más atrás), para pintar de atrás
     * hacia adelante. Con giro 0 el lado derecho de la moto (z negativo) es el que da a la cámara.
     */
    fun depthOf(point: Offset, z: Float, yawDegrees: Float): Float {
        val yaw = Math.toRadians(yawDegrees.toDouble())
        return (-(point.x - PIVOT_X) * sin(yaw) + z * cos(yaw)).toFloat()
    }

    /** La zona tocada: la más cercana en proporción a su tamaño, para que las pequeñas ganen. */
    fun hitTest(point: Offset, yawDegrees: Float = 0f, pitch: Float = PITCH): MotoPart? = hotspots
        .map { it to (point - project(it.center, it.z, yawDegrees, pitch)).getDistance() / it.radius }
        .filter { (_, ratio) -> ratio <= 1f }
        .minByOrNull { (_, ratio) -> ratio }
        ?.first?.part

    fun hotspot(part: MotoPart): Hotspot? = hotspots.firstOrNull { it.part == part }

    /** Piezas de cada parte. Las que no son de ninguna parte van en [structure]. */
    val parts: Map<MotoPart, List<Piece>> by lazy {
        mapOf(
            MotoPart.FRONT_WHEEL to wheel(frontHub, front = true),
            MotoPart.REAR_WHEEL to wheel(rearHub, front = false),
            MotoPart.ENGINE to engine(),
            MotoPart.CHAIN to chain(),
            MotoPart.TANK to tank(),
            MotoPart.FRONT_END to frontEnd(),
            MotoPart.LIGHTS to lights(),
            MotoPart.EXHAUST to exhaust(),
        )
    }

    /** Piezas ocultas que se dibujan punteadas (la batería va debajo del sillín). */
    val hiddenParts: Map<MotoPart, List<Piece>> by lazy { mapOf(MotoPart.BATTERY to battery()) }

    /** Rayos del rin, centrados en (0, 0) para poder girarlos. */
    val spokes: Path by lazy { spokes(Offset.Zero) }

    /** Ancho del rin donde se pintan los rayos. */
    const val RIM_DEPTH = 14f

    val structure: List<Piece> by lazy { structure() }

    private fun compass(center: Offset, radius: Float) = listOf(
        Offset(center.x, center.y - radius),
        Offset(center.x, center.y + radius),
        Offset(center.x - radius, center.y),
        Offset(center.x + radius, center.y),
    )

    private fun wheel(hub: Offset, front: Boolean): List<Piece> = buildList {
        // La trasera (140/60) es más ancha que la delantera (100/80).
        val tire = if (front) 24f else 32f
        add(Piece(circle(hub, TIRE_RADIUS - 6f), depth = tire, anchors = compass(hub, TIRE_RADIUS - 6f), material = Mat.RUBBER, tube = 20f))
        add(Piece(circle(hub, TIRE_RADIUS - 17f), depth = tire - 4f, material = Mat.METAL, tube = 2.5f))
        add(Piece(circle(hub, RIM_RADIUS), depth = RIM_DEPTH, material = Mat.DARK, tube = 7f))
        // Eje que atraviesa la moto.
        add(Piece(circle(hub, 16f), depth = 48f, anchors = listOf(hub), material = Mat.METAL, tube = 6f, solid = true))
        if (front) {
            // Disco y mordaza del lado izquierdo.
            add(Piece(circle(hub, 54f).apply { addOval(Rect(center = hub, radius = 46f)) }, depth = 30f, side = Side.NEAR, material = Mat.METAL, tube = 4f))
            add(
                Piece(
                    roundRect(Rect(hub.x - 52f, hub.y - 68f, hub.x - 18f, hub.y - 34f), 8f),
                    depth = 38f, side = Side.NEAR, solid = true, material = Mat.DARK,
                ),
            )
        } else {
            // Campana de freno al lado derecho (el de la cámara) y tensor de cadena.
            add(Piece(circle(hub, 40f), depth = 34f, side = Side.NEAR, material = Mat.METAL, tube = 8f))
            add(Piece(roundRect(Rect(hub.x + 10f, hub.y - 8f, hub.x + 46f, hub.y + 8f), 6f), depth = 46f, material = Mat.METAL, solid = true, across = false))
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

    private fun engine(): List<Piece> = listOf(
        // Cárter
        Piece(
            Path().apply {
                moveTo(470f, 300f); lineTo(588f, 300f); lineTo(612f, 342f); lineTo(602f, 418f)
                lineTo(548f, 446f); lineTo(472f, 432f); lineTo(452f, 372f); close()
            },
            depth = 50f,
            anchors = listOf(Offset(470f, 300f), Offset(588f, 300f), Offset(602f, 418f), Offset(548f, 446f), Offset(472f, 432f)),
            solid = true,
            material = Mat.DARK,
        ),
        // Cilindro inclinado hacia adelante, con aletas
        Piece(
            Path().apply {
                moveTo(560f, 302f); lineTo(640f, 268f); lineTo(670f, 332f); lineTo(606f, 358f); close()
                for (i in 1..4) {
                    val t = i / 5f
                    moveTo(lerp(560f, 640f, t), lerp(302f, 268f, t))
                    lineTo(lerp(606f, 670f, t), lerp(358f, 332f, t))
                }
            },
            depth = 38f,
            anchors = listOf(Offset(640f, 268f), Offset(670f, 332f)),
            solid = true,
            material = Mat.METAL,
        ),
        // Tapa del clutch al lado derecho
        Piece(
            circle(Offset(505f, 388f), 32f).apply { addOval(Rect(center = Offset(505f, 388f), radius = 14f)) },
            depth = 54f, side = Side.NEAR, material = Mat.METAL, solid = true,
        ),
        // Pedal de cambios (lado izquierdo) y estribos
        Piece(Path().apply { moveTo(430f, 432f); lineTo(478f, 432f); moveTo(468f, 432f); lineTo(500f, 452f) }, depth = 66f, side = Side.FAR, material = Mat.METAL, tube = 5f),
        Piece(Path().apply { moveTo(440f, 440f); lineTo(470f, 440f) }, depth = 66f, anchors = listOf(Offset(455f, 440f)), tube = 8f),
        // Cubre cárter (barriga) bajo el motor
        Piece(
            Path().apply { moveTo(472f, 438f); lineTo(548f, 452f); lineTo(604f, 424f); lineTo(612f, 444f); lineTo(560f, 474f); lineTo(484f, 466f); close() },
            depth = 46f, solid = true, material = Mat.DARK,
        ),
    )

    private fun chain(): List<Piece> = listOf(
        Piece(
            circle(Offset(462f, 410f), 20f).apply {
                addOval(Rect(center = rearHub, radius = 44f))
                moveTo(462f, 390f); lineTo(rearHub.x, rearHub.y - 44f)
                moveTo(462f, 430f); lineTo(rearHub.x, rearHub.y + 44f)
            },
            depth = 40f,
            side = Side.FAR,
            material = Mat.METAL,
            tube = 4f,
        ),
    )

    private fun tank(): List<Piece> = listOf(
        Piece(
            Path().apply {
                moveTo(470f, 236f)
                cubicTo(505f, 192f, 600f, 168f, 682f, 180f)
                lineTo(706f, 206f); lineTo(700f, 240f)
                cubicTo(660f, 268f, 600f, 284f, 540f, 290f)
                lineTo(472f, 282f); close()
            },
            depth = 80f,
            anchors = listOf(Offset(470f, 236f), Offset(682f, 180f), Offset(706f, 206f), Offset(540f, 290f)),
            solid = true,
            material = Mat.PAINT,
        ),
        // Carenaje lateral (shroud), uno a cada lado
        Piece(
            Path().apply {
                moveTo(628f, 252f); lineTo(704f, 238f); lineTo(694f, 300f); lineTo(612f, 310f); close()
                moveTo(642f, 270f); lineTo(690f, 262f)
            },
            depth = 92f,
            solid = true,
            material = Mat.PAINT,
            across = false,
        ),
        // Tapa de gasolina, encima y al centro
        Piece(roundRect(Rect(560f, 184f, 600f, 196f), 6f), depth = 10f, material = Mat.METAL, solid = true),
    )

    private fun frontEnd(): List<Piece> = listOf(
        // Barras telescópicas, unidas arriba (tijas) y abajo (eje)
        Piece(
            Path().apply {
                moveTo(702f, 214f); lineTo(778f, 424f)
                moveTo(716f, 208f); lineTo(792f, 420f)
            },
            depth = 46f,
            anchors = listOf(Offset(709f, 211f), Offset(730f, 270f)),
            material = Mat.METAL,
            tube = 9f,
        ),
        // Manubrio: los puños quedan bien afuera y el tubo los une
        Piece(
            Path().apply { moveTo(700f, 196f); lineTo(676f, 160f); lineTo(636f, 154f) },
            depth = 118f,
            anchors = listOf(Offset(676f, 160f)),
            tube = 8f,
        ),
        // Espejos
        Piece(Path().apply { moveTo(684f, 168f); lineTo(712f, 104f); addOval(Rect(698f, 76f, 744f, 104f)) }, depth = 104f, solid = true, tube = 4f, across = false),
        // Guardabarro delantero con volumen
        Piece(
            Path().apply {
                moveTo(708f, 336f)
                cubicTo(740f, 296f, 830f, 296f, 868f, 352f)
            },
            depth = 30f,
            anchors = listOf(Offset(708f, 336f), Offset(788f, 307f), Offset(868f, 352f)),
            material = Mat.PAINT,
            tube = 10f,
        ),
        // Tablero digital sobre la farola
        Piece(roundRect(Rect(684f, 170f, 722f, 194f), 5f), depth = 22f, anchors = listOf(Offset(684f, 182f)), solid = true),
    )

    private fun lights(): List<Piece> = listOf(
        // Farola angular con su carenaje
        Piece(
            Path().apply {
                moveTo(712f, 202f); lineTo(762f, 216f); lineTo(778f, 254f); lineTo(758f, 290f)
                lineTo(724f, 286f); lineTo(708f, 246f); close()
            },
            depth = 40f,
            anchors = listOf(Offset(712f, 202f), Offset(778f, 254f), Offset(758f, 290f)),
            solid = true,
            material = Mat.PAINT,
        ),
        Piece(
            Path().apply { moveTo(728f, 226f); lineTo(760f, 236f); lineTo(764f, 262f); lineTo(732f, 258f); close() },
            depth = 30f, solid = true, material = Mat.LENS,
        ),
        // Stop
        Piece(
            Path().apply { moveTo(168f, 206f); lineTo(196f, 214f); lineTo(190f, 224f); lineTo(172f, 218f); close() },
            depth = 22f,
            anchors = listOf(Offset(168f, 206f), Offset(190f, 224f)),
            solid = true,
            material = Mat.TAIL_LENS,
        ),
        // Direccionales traseras y delanteras, una a cada lado
        Piece(Path().apply { moveTo(214f, 300f); lineTo(184f, 296f) }, depth = 46f, tube = 4f),
        Piece(circle(Offset(180f, 296f), 7f), depth = 46f, solid = true, material = Mat.AMBER, blinker = true, across = false),
        Piece(Path().apply { moveTo(714f, 222f); lineTo(738f, 226f) }, depth = 58f, tube = 4f),
        Piece(circle(Offset(742f, 226f), 7f), depth = 58f, solid = true, material = Mat.AMBER, blinker = true, across = false),
    )

    private fun exhaust(): List<Piece> = listOf(
        // Va al lado derecho de la FZ, el que se ve en la vista lateral.
        Piece(
            Path().apply {
                moveTo(652f, 345f)
                cubicTo(646f, 420f, 602f, 466f, 520f, 466f)
                lineTo(456f, 456f)
            },
            depth = -EXHAUST_Z - 20f,
            side = Side.NEAR,
            material = Mat.METAL,
            tube = 9f,
        ),
        Piece(
            Path().apply {
                moveTo(456f, 440f); lineTo(334f, 374f); lineTo(318f, 392f); lineTo(448f, 472f); close()
                moveTo(400f, 406f); lineTo(388f, 428f)
            },
            depth = -EXHAUST_Z,
            side = Side.NEAR,
            solid = true,
            material = Mat.METAL,
        ),
        // Protector de calor del silenciador
        Piece(
            Path().apply { moveTo(440f, 438f); lineTo(372f, 400f); lineTo(366f, 410f); lineTo(434f, 450f); close() },
            depth = -EXHAUST_Z + 6f,
            side = Side.NEAR,
            solid = true,
            material = Mat.DARK,
        ),
    )

    private fun battery(): List<Piece> = listOf(
        Piece(roundRect(Rect(382f, 284f, 440f, 326f), 6f), depth = 28f, anchors = listOf(Offset(382f, 284f), Offset(440f, 284f))),
        Piece(
            Path().apply {
                moveTo(392f, 278f); lineTo(392f, 284f)
                moveTo(428f, 278f); lineTo(428f, 284f)
                moveTo(402f, 305f); lineTo(414f, 305f); moveTo(408f, 299f); lineTo(408f, 311f)
            },
            depth = 28f,
            side = Side.NEAR,
        ),
    )

    private fun structure(): List<Piece> = listOf(
        // Sillín partido
        Piece(
            Path().apply {
                moveTo(476f, 238f)
                cubicTo(440f, 242f, 404f, 254f, 378f, 256f)
                lineTo(364f, 244f)
                cubicTo(334f, 236f, 302f, 230f, 276f, 228f)
                lineTo(282f, 246f); lineTo(380f, 268f); lineTo(470f, 272f); close()
            },
            depth = 58f,
            anchors = listOf(Offset(476f, 238f), Offset(378f, 256f), Offset(276f, 228f)),
            solid = true,
            material = Mat.SEAT,
        ),
        // Colín
        Piece(
            Path().apply { moveTo(380f, 270f); lineTo(252f, 262f); lineTo(164f, 206f); lineTo(282f, 232f); lineTo(364f, 248f); close() },
            depth = 38f,
            anchors = listOf(Offset(164f, 206f), Offset(252f, 262f)),
            solid = true,
            material = Mat.PAINT,
        ),
        // Tapa lateral bajo el sillín
        Piece(
            Path().apply { moveTo(382f, 270f); lineTo(470f, 274f); lineTo(470f, 286f); lineTo(452f, 330f); lineTo(404f, 322f); close() },
            depth = 52f,
            solid = true,
            material = Mat.PAINT,
            across = false,
        ),
        // Parrilla del parrillero
        Piece(Path().apply { moveTo(300f, 238f); lineTo(232f, 240f); lineTo(216f, 256f) }, depth = 46f, anchors = listOf(Offset(216f, 256f)), tube = 6f),
        // Guardabarro trasero y porta placa, al centro
        Piece(Path().apply { moveTo(252f, 262f); lineTo(214f, 300f) }, depth = 8f, tube = 6f),
        Piece(roundRect(Rect(188f, 300f, 232f, 334f), 4f), depth = 3f, solid = true, material = Mat.PLATE),
        // Cabeza de dirección al centro
        Piece(Path().apply { moveTo(706f, 214f); lineTo(652f, 282f); lineTo(622f, 300f) }, tube = 12f),
        // Subchasis a los lados
        Piece(Path().apply { moveTo(472f, 282f); lineTo(452f, 372f); moveTo(420f, 270f); lineTo(452f, 372f) }, depth = 34f, tube = 7f),
        // Tijera (basculante) con eje pivote
        Piece(
            Path().apply {
                moveTo(456f, 372f); lineTo(rearHub.x + 4f, rearHub.y - 14f)
                moveTo(460f, 398f); lineTo(rearHub.x + 8f, rearHub.y + 12f)
            },
            depth = 44f,
            anchors = listOf(Offset(456f, 385f)),
            tube = 9f,
        ),
        Piece(circle(Offset(456f, 385f), 10f), depth = 44f, solid = true, material = Mat.METAL),
        // Monoamortiguador con resorte, al centro
        Piece(
            Path().apply {
                moveTo(398f, 276f)
                for (i in 0..7) {
                    val t = i / 7f
                    val x = lerp(400f, 426f, t) + if (i % 2 == 0) -9f else 9f
                    lineTo(x, lerp(282f, 362f, t))
                }
                lineTo(428f, 372f)
            },
            material = Mat.METAL,
            tube = 4f,
        ),
        // Estribos del parrillero
        Piece(Path().apply { moveTo(318f, 330f); lineTo(346f, 330f) }, depth = 70f, anchors = listOf(Offset(332f, 330f)), tube = 7f),
    )

    private fun circle(center: Offset, radius: Float) = Path().apply {
        addOval(Rect(center = center, radius = radius))
    }

    private fun roundRect(rect: Rect, radius: Float) = Path().apply {
        addRoundRect(RoundRect(rect, CornerRadius(radius)))
    }

    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
}
