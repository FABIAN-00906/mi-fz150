package com.fabian.mifz150.ui.moto

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.fabian.mifz150.domain.DueState
import com.fabian.mifz150.domain.MotoLook
import com.fabian.mifz150.domain.MotoPaint
import com.fabian.mifz150.domain.MotoPart
import com.fabian.mifz150.domain.MotoStyle
import com.fabian.mifz150.ui.components.dueColor
import com.fabian.mifz150.ui.moto.MotoBlueprint.CameraView
import com.fabian.mifz150.ui.moto.MotoBlueprint.Mat
import com.fabian.mifz150.ui.theme.MiFzTheme
import com.fabian.mifz150.ui.theme.MotoColors
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private val CenterOfMoto = Offset(MotoBlueprint.PIVOT_X, MotoBlueprint.HEIGHT / 2f)
private val TailRed = Color(0xFFFF3B5C)
private val Amber = Color(0xFFFFB020)
private val Smoke = Color(0xFF9AA4B2)
private val DisplayCyan = Color(0xFF5EF2FF)

private const val FAR_ALPHA = 0.32f
private const val EDGE_ALPHA = 0.45f
private const val MAX_USER_ZOOM = 3f

/** Lo que se mueve solo en cada cuadro: tiempo, revoluciones y giro de las llantas. */
@Stable
private class MotoMotion {
    var time by mutableFloatStateOf(0f)
    var rpm by mutableFloatStateOf(0f)
    var rearWheel by mutableFloatStateOf(0f)
    var frontWheel by mutableFloatStateOf(0f)
}

/**
 * La moto en 3D. Se gira arrastrando de lado (con impulso), se acerca con dos dedos y al
 * tocar una parte la cámara va hasta ella y la resalta con el color de su estado.
 * Con [showControls] aparece la barra para encenderla, acelerar, poner las luces de
 * parqueo, cambiar la vista, dejarla girando sola, cambiar de estilo y de pintura.
 */
@Composable
fun InteractiveMoto(
    selected: MotoPart?,
    partStates: Map<MotoPart, DueState>,
    onSelect: (MotoPart?) -> Unit,
    modifier: Modifier = Modifier,
    showControls: Boolean = false,
    look: MotoLook = MotoLook(),
    motoColorName: String? = null,
    onLookChange: (MotoLook) -> Unit = {},
) {
    val colors = MiFzTheme.moto
    val stateColors = DueState.entries.associateWith { dueColor(it) }
    val paint = look.paintFor(motoColorName)
    val paintColor by animateColorAsState(Color(paint.argb), tween(500), label = "paint")
    val realMix by animateFloatAsState(if (look.style == MotoStyle.REAL) 1f else 0f, tween(450), label = "style")

    val zoom = remember { Animatable(1f) }
    val focus = remember { Animatable(CenterOfMoto, Offset.VectorConverter) }
    val highlight = remember { Animatable(0f) }
    // Arranca girada de más y se acomoda: la presentación deja ver que es 3D.
    val yaw = remember { Animatable(MotoBlueprint.DEFAULT_YAW - 50f) }
    val pitch = remember { Animatable(MotoBlueprint.PITCH) }
    var userZoom by remember { mutableFloatStateOf(1f) }
    var camera by rememberSaveable { mutableStateOf(CameraView.THREE_QUARTERS) }
    var engineOn by rememberSaveable { mutableStateOf(false) }
    var hazards by rememberSaveable { mutableStateOf(false) }
    var autoRotate by rememberSaveable { mutableStateOf(false) }
    var throttle by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf<String?>(null) }
    val power by animateFloatAsState(if (engineOn) 1f else 0f, tween(600), label = "power")
    val motion = remember { MotoMotion() }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val currentSelected by rememberUpdatedState(selected)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentEngineOn by rememberUpdatedState(engineOn)
    val currentThrottle by rememberUpdatedState(throttle)
    val currentAutoRotate by rememberUpdatedState(autoRotate)
    val currentDragging by rememberUpdatedState(dragging)

    fun goTo(view: CameraView) {
        camera = view
        val target = view.yaw + 360f * ((yaw.value - view.yaw) / 360f).roundToInt()
        scope.launch { yaw.animateTo(target, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessVeryLow)) }
        scope.launch { pitch.animateTo(view.pitch, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessVeryLow)) }
        userZoom = 1f
    }

    LaunchedEffect(Unit) {
        yaw.animateTo(MotoBlueprint.DEFAULT_YAW, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessVeryLow))
    }

    LaunchedEffect(toast) {
        if (toast != null) {
            delay(1_400)
            toast = null
        }
    }

    // Un solo ciclo por cuadro mueve el motor, las llantas y el giro automático.
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            val now = withInfiniteAnimationFrameNanos { it }
            val dt = if (last == 0L) 0f else ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
            last = now
            motion.time += dt
            val target = when {
                !currentEngineOn -> 0f
                currentThrottle -> 1f
                else -> 0.12f
            }
            val response = if (target > motion.rpm) 2.6f else 1.4f
            motion.rpm += (target - motion.rpm) * min(1f, dt * response)
            // Con la moto en el gato, la rueda trasera gira con el acelerador.
            val rearSpeed = (motion.rpm - 0.12f).coerceAtLeast(0f) * 1_400f
            motion.rearWheel = (motion.rearWheel + rearSpeed * dt) % 360f
            if (currentSelected == MotoPart.REAR_WHEEL) motion.rearWheel = (motion.rearWheel + 150f * dt) % 360f
            if (currentSelected == MotoPart.FRONT_WHEEL) motion.frontWheel = (motion.frontWheel + 150f * dt) % 360f
            if (currentAutoRotate && !currentDragging && currentSelected == null) yaw.snapTo(yaw.value + 22f * dt)
        }
    }

    LaunchedEffect(selected) {
        val hotspot = selected?.let(MotoBlueprint::hotspot)
        val spec = spring<Float>(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow)
        coroutineScope {
            launch { zoom.animateTo(hotspot?.zoom ?: 1f, spec) }
            launch {
                focus.animateTo(
                    hotspot?.center ?: CenterOfMoto,
                    spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow),
                )
            }
            launch {
                highlight.snapTo(0f)
                if (hotspot != null) highlight.animateTo(1f, tween(450))
            }
        }
    }

    val infinite = rememberInfiniteTransition(label = "moto")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse",
    )

    Box(modifier) {
        Canvas(
            Modifier
                .matchParentSize()
                .semantics { contentDescription = "Moto en 3D. Toca una parte para ver su historial o arrastra para girarla." }
                .pointerInput(Unit) {
                    detectTapGestures { tap ->
                        val view = yaw.value
                        val virtual = toVirtual(
                            tap,
                            size.width.toFloat(),
                            size.height.toFloat(),
                            zoom.value * userZoom,
                            MotoBlueprint.project(focus.value, 0f, view, pitch.value),
                        )
                        val hit = MotoBlueprint.hitTest(virtual, view, pitch.value)
                        if (hit != null) haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                        currentOnSelect(if (hit == null || hit == currentSelected) null else hit)
                    }
                }
                .pointerInput(Unit) {
                    val tracker = VelocityTracker()
                    detectHorizontalDragGestures(
                        onDragStart = {
                            dragging = true
                            tracker.resetTracking()
                            scope.launch { yaw.stop() }
                        },
                        onDragEnd = {
                            dragging = false
                            val velocity = tracker.calculateVelocity().x
                            scope.launch { yaw.animateDecay(-velocity * 0.28f, exponentialDecay(frictionMultiplier = 1.6f)) }
                        },
                        onDragCancel = { dragging = false },
                    ) { change, dragAmount ->
                        change.consume()
                        tracker.addPosition(change.uptimeMillis, change.position)
                        scope.launch { yaw.snapTo(yaw.value - dragAmount * 0.28f) }
                    }
                }
                .pointerInput(Unit) {
                    // Zoom con dos dedos; con uno solo no se toca nada (deja hacer scroll).
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        do {
                            val event = awaitPointerEvent()
                            if (event.changes.count { it.pressed } >= 2) {
                                val change = event.calculateZoom()
                                if (change != 1f) {
                                    userZoom = (userZoom * change).coerceIn(1f, MAX_USER_ZOOM)
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                },
        ) {
            val view = yaw.value
            val tilt = pitch.value
            val totalZoom = zoom.value * userZoom
            val scale = fitScale(size) * totalZoom
            val stroke = 3.4f / sqrt(totalZoom)
            val dimmed = if (selected != null) 0.35f + 0.65f * (1f - highlight.value) else 1f
            val rpm = motion.rpm
            val time = motion.time
            val shakeAmp = power * (0.7f + rpm * 1.8f)
            val shake = if (shakeAmp > 0f) Offset(sin(time * 90f) * 0.9f, cos(time * 130f) * 1.2f) * shakeAmp else Offset.Zero
            val cameraPoint = MotoBlueprint.project(focus.value, 0f, view, tilt)
            val blinkOn = hazards && (time * 1.6f) % 1f < 0.5f

            withTransform({
                translate(size.width / 2f, size.height / 2f)
                scale(scale, scale, pivot = Offset.Zero)
                translate(-cameraPoint.x, -cameraPoint.y)
            }) {
                drawFloor(colors.floor, view)
                if (power > 0f) drawHeadlightBeam(colors, view, tilt, power)

                translate(shake.x, shake.y) {
                    val scene = Scene(
                        colors = colors,
                        stateColors = stateColors,
                        partStates = partStates,
                        selected = selected,
                        highlight = highlight.value,
                        dimmed = dimmed,
                        stroke = stroke,
                        yaw = view,
                        pitch = tilt,
                        power = power,
                        paint = paintColor,
                        rearWheel = motion.rearWheel,
                        frontWheel = motion.frontWheel,
                    )
                    if (realMix < 1f) drawNeonMoto(scene, 1f - realMix)
                    if (realMix > 0f) drawRealMoto(scene, realMix)
                    if (power > 0f) {
                        drawTailLight(view, tilt, power)
                        drawSmoke(view, tilt, time, power, rpm)
                        drawDashboard(scene, rpm)
                    }
                    if (blinkOn) drawBlinkers(scene)
                }

                MotoBlueprint.hotspots.forEach { spot ->
                    val color = stateColors.getValue(partStates[spot.part] ?: DueState.NO_INTERVAL)
                    val isSelected = spot.part == selected
                    if (selected == null || isSelected) {
                        drawHotspot(spot, MotoBlueprint.project(spot.center, spot.z, view, tilt), color, pulse, isSelected, totalZoom)
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = toast != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp),
        ) {
            Text(
                toast.orEmpty(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }

        if (showControls) {
            AnimatedVisibility(
                visible = selected == null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    ToggleControl(engineOn, Icons.Rounded.PowerSettingsNew, if (engineOn) "Apagar la moto" else "Encender la moto", colors.ok) {
                        engineOn = it
                        if (!it) throttle = false
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        toast = if (it) "Moto encendida" else "Moto apagada"
                    }
                    ThrottleControl(enabled = engineOn, pressed = throttle) { pressing ->
                        throttle = pressing
                        if (pressing) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    ToggleControl(hazards, Icons.Rounded.Warning, if (hazards) "Apagar luces de parqueo" else "Luces de parqueo", Amber) {
                        hazards = it
                        toast = if (it) "Luces de parqueo" else "Parqueo apagado"
                    }
                    SmallControl(Icons.Rounded.Videocam, "Cambiar la vista") {
                        goTo(camera.next)
                        toast = "Vista: ${camera.label}"
                    }
                    ToggleControl(autoRotate, Icons.Rounded.Autorenew, if (autoRotate) "Dejar de girar" else "Girar sola", colors.ok) {
                        autoRotate = it
                        toast = if (it) "Girando sola" else "Giro detenido"
                    }
                    SmallControl(Icons.Rounded.ViewInAr, "Cambiar el estilo") {
                        val next = if (look.style == MotoStyle.REAL) MotoStyle.NEON else MotoStyle.REAL
                        onLookChange(look.copy(style = next))
                        toast = "Estilo: ${next.label}"
                    }
                    if (look.style == MotoStyle.REAL) {
                        SmallControl(Icons.Rounded.Palette, "Cambiar la pintura", tint = Color(paint.argb).takeIf { paint != MotoPaint.BLACK }) {
                            val next = paint.next
                            onLookChange(look.copy(paint = next))
                            toast = "Pintura: ${next.label}"
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallControl(icon: ImageVector, description: String, tint: Color? = null, onClick: () -> Unit) {
    FilledTonalIconButton(onClick = onClick, modifier = Modifier.size(40.dp)) {
        Icon(icon, description, tint = tint ?: LocalContentColor.current)
    }
}

@Composable
private fun ToggleControl(
    checked: Boolean,
    icon: ImageVector,
    description: String,
    activeColor: Color,
    onChange: (Boolean) -> Unit,
) {
    FilledTonalIconToggleButton(
        checked = checked,
        onCheckedChange = onChange,
        modifier = Modifier.size(40.dp),
        colors = IconButtonDefaults.filledTonalIconToggleButtonColors(
            checkedContainerColor = activeColor.copy(alpha = 0.3f),
            checkedContentColor = activeColor,
        ),
    ) {
        Icon(icon, description)
    }
}

/** Se mantiene presionado para acelerar; al soltar, el motor baja a ralentí. */
@Composable
private fun ThrottleControl(enabled: Boolean, pressed: Boolean, onPress: (Boolean) -> Unit) {
    val container = when {
        !enabled -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f)
        pressed -> MiFzTheme.moto.overdue.copy(alpha = 0.35f)
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    val content = when {
        !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        pressed -> MiFzTheme.moto.overdue
        else -> MaterialTheme.colorScheme.onSecondaryContainer
    }
    val currentOnPress by rememberUpdatedState(onPress)
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(container)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(onPress = {
                    currentOnPress(true)
                    tryAwaitRelease()
                    currentOnPress(false)
                })
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Speed, "Acelerar (mantén presionado)", tint = content)
    }
}

/** Todo lo que se necesita para pintar las piezas en un cuadro. */
private class Scene(
    val colors: MotoColors,
    val stateColors: Map<DueState, Color>,
    val partStates: Map<MotoPart, DueState>,
    val selected: MotoPart?,
    val highlight: Float,
    val dimmed: Float,
    val stroke: Float,
    val yaw: Float,
    val pitch: Float,
    val power: Float,
    val paint: Color,
    val rearWheel: Float,
    val frontWheel: Float,
) {
    val cosYaw = cos(Math.toRadians(yaw.toDouble())).toFloat()

    /** El lado de la moto que da a la cámara: -1 el derecho, 1 el izquierdo. */
    val cameraSide = if (cosYaw >= 0f) -1f else 1f
    val gradient = Brush.linearGradient(
        listOf(colors.outlineStart, colors.outlineEnd),
        start = Offset(MotoBlueprint.WIDTH, 0f),
        end = Offset(0f, MotoBlueprint.HEIGHT),
    )
    val solidFill = Brush.verticalGradient(
        listOf(colors.outlineStart.copy(alpha = 0.22f), colors.outlineEnd.copy(alpha = 0.04f)),
        startY = 160f,
        endY = 480f,
    )

    /** Luz de la escena: de lado se ve más iluminada que de frente. */
    val light = 0.78f + 0.22f * abs(cosYaw)

    fun tintOf(part: MotoPart) = stateColors.getValue(partStates[part] ?: DueState.NO_INTERVAL)

    fun alphaFor(part: MotoPart?) = if (part != null && part == selected) 1f else dimmed

    fun isFar(z: Float) = z * cosYaw > 0f

    fun color(mat: Mat): Color = when (mat) {
        Mat.PAINT -> paint
        Mat.DARK -> Color(0xFF2B2E35)
        Mat.METAL -> Color(0xFFB9C0CA)
        Mat.RUBBER -> Color(0xFF17181C)
        Mat.SEAT -> Color(0xFF1F2026)
        Mat.LENS -> Color(0xFFDDF3FF)
        Mat.TAIL_LENS -> Color(0xFFB3122E)
        Mat.AMBER -> Color(0xFFE08A00)
        Mat.PLATE -> Color(0xFFF4C430)
    }

    /** Las piezas, cada una con su parte y si va oculta (punteada). */
    val pieces: List<Triple<MotoPart?, MotoBlueprint.Piece, Boolean>> = buildList {
        MotoBlueprint.structure.forEach { add(Triple(null, it, false)) }
        MotoBlueprint.parts.forEach { (part, list) -> list.forEach { add(Triple(part, it, false)) } }
        MotoBlueprint.hiddenParts.forEach { (part, list) -> list.forEach { add(Triple(part, it, true)) } }
    }
}

/** Una capa por pintar, ordenada de atrás hacia adelante. */
private sealed interface DrawOp {
    val depth: Float

    class Layer(
        val part: MotoPart?,
        val piece: MotoBlueprint.Piece,
        val hidden: Boolean,
        val z: Float,
        val shade: Float,
        val front: Boolean,
        override val depth: Float,
    ) : DrawOp

    class Edge(val part: MotoPart?, val piece: MotoBlueprint.Piece, val anchor: Offset, override val depth: Float) : DrawOp

    class Spokes(val hub: Offset, val angle: Float, val part: MotoPart, override val depth: Float) : DrawOp
}

private fun Scene.spokeOps(): List<DrawOp> = listOf(
    DrawOp.Spokes(
        MotoBlueprint.rearHub, rearWheel, MotoPart.REAR_WHEEL,
        MotoBlueprint.depthOf(MotoBlueprint.rearHub, cameraSide * MotoBlueprint.RIM_DEPTH, yaw),
    ),
    DrawOp.Spokes(
        MotoBlueprint.frontHub, frontWheel, MotoPart.FRONT_WHEEL,
        MotoBlueprint.depthOf(MotoBlueprint.frontHub, cameraSide * MotoBlueprint.RIM_DEPTH, yaw),
    ),
)

/** Pinta en las coordenadas de una capa z de la moto (girada según la cámara). */
private inline fun DrawScope.inLayer(z: Float, scene: Scene, block: DrawScope.() -> Unit) {
    val rad = Math.toRadians(scene.yaw.toDouble())
    withTransform({
        translate(MotoBlueprint.PIVOT_X + z * sin(rad).toFloat(), -z * scene.pitch)
        scale(cos(rad).toFloat(), 1f, pivot = Offset.Zero)
        translate(-MotoBlueprint.PIVOT_X, 0f)
    }, block)
}

// ---------- Estilo neón: alambre brillante ----------

private fun DrawScope.drawNeonMoto(scene: Scene, mix: Float) = with(scene) {
    val ops = buildList {
        pieces.forEach { (part, piece, hidden) ->
            piece.layers.forEach { z -> add(DrawOp.Layer(part, piece, hidden, z, 1f, !isFar(z), MotoBlueprint.depthOf(piece.center, z, yaw))) }
            if (!hidden && piece.depth > 0f) {
                piece.anchors.forEach { a -> add(DrawOp.Edge(part, piece, a, MotoBlueprint.depthOf(a, 0f, yaw))) }
            }
        }
        addAll(spokeOps())
    }.sortedByDescending { it.depth }

    ops.forEach { op ->
        when (op) {
            is DrawOp.Layer -> {
                val isSelected = op.part != null && op.part == selected
                val alpha = mix * (if (isFar(op.z)) FAR_ALPHA else 1f) * alphaFor(op.part)
                inLayer(op.z, scene) {
                    when {
                        op.hidden -> drawHidden(op.piece.path, if (isSelected) tintOf(op.part!!) else colors.hidden, isSelected, alpha, scene)
                        isSelected -> {
                            val tint = tintOf(op.part!!)
                            drawPath(op.piece.path, tint.copy(alpha = 0.18f * highlight * alpha))
                            drawNeon(op.piece.path, Brush.linearGradient(listOf(tint, tint)), tint.copy(alpha = 0.4f), stroke * 1.2f, alpha)
                        }
                        else -> {
                            if (op.piece.solid && !isFar(op.z)) drawPath(op.piece.path, solidFill, alpha = alpha)
                            drawNeon(op.piece.path, gradient, colors.glow, stroke, alpha, 1f + 0.4f * power)
                        }
                    }
                }
            }
            is DrawOp.Edge -> {
                val isSelected = op.part != null && op.part == selected
                drawLine(
                    if (isSelected) tintOf(op.part!!) else colors.outlineStart,
                    MotoBlueprint.project(op.anchor, -op.piece.depth, yaw, pitch),
                    MotoBlueprint.project(op.anchor, op.piece.depth, yaw, pitch),
                    strokeWidth = stroke * 0.8f,
                    cap = StrokeCap.Round,
                    alpha = (EDGE_ALPHA * (if (isSelected) 2f else dimmed) * mix).coerceAtMost(1f),
                )
            }
            is DrawOp.Spokes -> inLayer(cameraSide * MotoBlueprint.RIM_DEPTH, scene) {
                translate(op.hub.x, op.hub.y) {
                    rotate(op.angle, pivot = Offset.Zero) {
                        drawPath(MotoBlueprint.spokes, gradient, alpha = alphaFor(op.part) * mix, style = Stroke(stroke * 0.9f, cap = StrokeCap.Round))
                    }
                }
            }
        }
    }
}

// ---------- Estilo realista: piezas sólidas con volumen, pintura y brillo ----------

/** Capas en que se "rebana" una pieza sólida para darle grosor. */
private fun MotoBlueprint.Piece.slices(pitch: Float): List<Float> {
    val extruded = solid || material == Mat.RUBBER
    if (!extruded) return layers
    fun range(from: Float, to: Float): List<Float> {
        // Suficientes rebanadas para que no se noten escalones, más si se mira desde arriba.
        val count = ((to - from) * pitch.coerceAtLeast(0.15f) / 2.5f + 2f).toInt().coerceIn(3, 18)
        return List(count) { i -> from + (to - from) * i / (count - 1) }
    }
    return when {
        depth == 0f -> range(-4f, 4f)
        side == MotoBlueprint.Side.NEAR -> range(-depth - 4f, -depth + 4f)
        side == MotoBlueprint.Side.FAR -> range(depth - 4f, depth + 4f)
        !across -> range(-depth - 3f, -depth + 3f) + range(depth - 3f, depth + 3f)
        else -> range(-depth, depth)
    }
}

private fun DrawScope.drawRealMoto(scene: Scene, mix: Float) = with(scene) {
    val ops = buildList {
        pieces.forEach { (part, piece, hidden) ->
            if (hidden) {
                // La batería solo se muestra (punteada) cuando se escoge.
                if (part == selected) piece.layers.forEach { z -> add(DrawOp.Layer(part, piece, true, z, 1f, true, -10_000f)) }
                return@forEach
            }
            val zs = piece.slices(pitch).sortedByDescending { MotoBlueprint.depthOf(piece.center, it, yaw) }
            // Si va una pieza a cada lado (espejos), cada lado tiene su cara de adelante.
            val nearestPerSide = zs.groupBy { it < 0f }.values.map { group -> group.last() }.toSet()
            zs.forEachIndexed { i, z ->
                val t = if (zs.size == 1) 1f else i / (zs.size - 1f)
                val front = if (piece.across || !piece.solid) i == zs.lastIndex else z in nearestPerSide
                add(DrawOp.Layer(part, piece, false, z, 0.5f + 0.5f * t, front, MotoBlueprint.depthOf(piece.center, z, yaw)))
            }
            if (!piece.solid && piece.material != Mat.RUBBER && piece.depth > 0f) {
                piece.anchors.forEach { a -> add(DrawOp.Edge(part, piece, a, MotoBlueprint.depthOf(a, 0f, yaw))) }
            }
        }
        addAll(spokeOps())
    }.sortedByDescending { it.depth }

    ops.forEach { op ->
        when (op) {
            is DrawOp.Layer -> inLayer(op.z, scene) {
                if (op.hidden) {
                    drawHidden(op.piece.path, tintOf(op.part!!), true, mix, scene)
                } else {
                    drawRealLayer(op, mix * alphaFor(op.part), scene)
                }
            }
            is DrawOp.Edge -> drawLine(
                shade(color(op.piece.material), 0.7f * light),
                MotoBlueprint.project(op.anchor, -op.piece.depth, yaw, pitch),
                MotoBlueprint.project(op.anchor, op.piece.depth, yaw, pitch),
                strokeWidth = op.piece.tube,
                cap = StrokeCap.Round,
                alpha = mix * alphaFor(op.part),
            )
            is DrawOp.Spokes -> inLayer(cameraSide * MotoBlueprint.RIM_DEPTH, scene) {
                translate(op.hub.x, op.hub.y) {
                    rotate(op.angle, pivot = Offset.Zero) {
                        val alpha = mix * alphaFor(op.part)
                        drawPath(MotoBlueprint.spokes, Color(0xFF34373F), alpha = alpha, style = Stroke(6f, cap = StrokeCap.Round))
                        drawPath(MotoBlueprint.spokes, paint.copy(alpha = 0.55f), alpha = alpha, style = Stroke(1.6f, cap = StrokeCap.Round))
                    }
                }
            }
        }
    }

    // La parte escogida brilla encima de todo con el color de su estado.
    val chosen = selected
    if (chosen != null) {
        val tint = tintOf(chosen)
        MotoBlueprint.parts[chosen].orEmpty().forEach { piece ->
            val z = piece.layers.minByOrNull { MotoBlueprint.depthOf(piece.center, it, yaw) } ?: 0f
            inLayer(z, scene) {
                drawPath(piece.path, tint.copy(alpha = 0.16f * highlight * mix))
                drawNeon(piece.path, Brush.linearGradient(listOf(tint, tint)), tint.copy(alpha = 0.35f), stroke * 1.1f, highlight * mix)
            }
        }
    }
}

private fun DrawScope.drawRealLayer(op: DrawOp.Layer, alpha: Float, scene: Scene) = with(scene) {
    val piece = op.piece
    val base = color(piece.material)
    when {
        piece.solid -> {
            drawPath(piece.path, shade(base, op.shade * light), alpha = alpha)
            if (op.front) {
                if (piece.material == Mat.PAINT || piece.material == Mat.LENS) {
                    // Brillo de la pintura: luz desde arriba.
                    val bounds = piece.bounds
                    drawPath(
                        piece.path,
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.32f), Color.Transparent),
                            bounds.top,
                            bounds.top + bounds.height * 0.6f,
                        ),
                        alpha = alpha,
                    )
                }
                drawPath(
                    piece.path,
                    lerp(base, Color.White, 0.35f),
                    alpha = alpha * 0.8f,
                    style = Stroke(1.6f, join = StrokeJoin.Round, cap = StrokeCap.Round),
                )
            }
        }
        piece.material == Mat.RUBBER -> {
            drawPath(piece.path, shade(base, op.shade * light + 0.2f), alpha = alpha, style = Stroke(piece.tube))
            if (op.front) {
                // Labrado de la llanta.
                drawPath(
                    piece.path,
                    Color(0xFF3A3D45),
                    alpha = alpha,
                    style = Stroke(piece.tube * 0.55f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 9f))),
                )
            }
        }
        else -> {
            val far = isFar(op.z)
            drawPath(
                piece.path,
                shade(base, (if (far) 0.55f else 1f) * light),
                alpha = alpha,
                style = Stroke(piece.tube, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            if (!far) {
                drawPath(
                    piece.path,
                    lerp(base, Color.White, 0.45f),
                    alpha = alpha * 0.7f,
                    style = Stroke((piece.tube * 0.25f).coerceAtLeast(1f), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
        }
    }
}

private fun shade(color: Color, amount: Float): Color = lerp(Color.Black, color, amount.coerceIn(0f, 1f))

// ---------- Efectos ----------

private fun DrawScope.drawHidden(path: Path, tint: Color, selected: Boolean, alpha: Float, scene: Scene) {
    if (selected) drawPath(path, tint.copy(alpha = 0.2f * scene.highlight))
    drawPath(
        path,
        tint.copy(alpha = if (selected) alpha else 0.8f * alpha),
        style = Stroke(width = scene.stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)), cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawNeon(path: Path, brush: Brush, glow: Color, width: Float, alpha: Float, glowBoost: Float = 1f) {
    drawPath(path, glow, alpha = (alpha * 0.6f * glowBoost).coerceAtMost(1f), style = Stroke(width * 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(path, brush, alpha = alpha, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** La sombra en el piso se estira o se encoge según desde dónde se mire. */
private fun DrawScope.drawFloor(color: Color, yaw: Float) {
    val y = MotoBlueprint.GROUND_Y
    val rad = Math.toRadians(yaw.toDouble())
    val width = 840f * abs(cos(rad).toFloat()) + 260f * abs(sin(rad).toFloat())
    val depth = 44f + 60f * abs(sin(rad).toFloat())
    drawOval(
        brush = Brush.radialGradient(
            listOf(color, Color.Transparent),
            center = Offset(MotoBlueprint.PIVOT_X, y),
            radius = width / 2f,
        ),
        topLeft = Offset(MotoBlueprint.PIVOT_X - width / 2f, y - depth / 2f),
        size = Size(width, depth),
    )
    drawLine(
        Brush.horizontalGradient(listOf(Color.Transparent, color.copy(alpha = 1f), Color.Transparent), 40f, 960f),
        Offset(40f, y),
        Offset(960f, y),
        strokeWidth = 2f,
    )
}

/** Cono de luz de la farola hacia donde mire la moto. */
private fun DrawScope.drawHeadlightBeam(colors: MotoColors, yaw: Float, pitch: Float, power: Float) {
    val tip = MotoBlueprint.project(MotoBlueprint.headlightTip, 0f, yaw, pitch)
    val forward = MotoBlueprint.project(MotoBlueprint.headlightTip + Offset(400f, 0f), 0f, yaw, pitch) - tip
    val reach = forward.x * 1.3f
    if (abs(reach) > 40f) {
        val beam = Path().apply {
            moveTo(tip.x, tip.y - 22f)
            lineTo(tip.x + reach, tip.y - 120f)
            lineTo(tip.x + reach, tip.y + 200f)
            lineTo(tip.x, tip.y + 22f)
            close()
        }
        drawPath(
            beam,
            Brush.horizontalGradient(listOf(colors.outlineStart.copy(alpha = 0.45f * power), Color.Transparent), tip.x, tip.x + reach),
        )
    }
    drawCircle(
        Brush.radialGradient(listOf(Color.White.copy(alpha = 0.9f * power * facing(yaw, towardFront = true)), Color.Transparent), tip, 52f),
        radius = 52f,
        center = tip,
    )
}

private fun DrawScope.drawTailLight(yaw: Float, pitch: Float, power: Float) {
    val tail = MotoBlueprint.project(MotoBlueprint.tailLight, 0f, yaw, pitch)
    val alpha = 0.85f * power * facing(yaw, towardFront = false)
    drawCircle(Brush.radialGradient(listOf(TailRed.copy(alpha = alpha), Color.Transparent), tail, 54f), 54f, tail)
}

/** Qué tanto se ve una luz según hacia dónde mire: la farola de frente, el stop de atrás. */
private fun facing(yaw: Float, towardFront: Boolean): Float {
    val s = sin(Math.toRadians(yaw.toDouble())).toFloat()
    return (0.45f + 0.75f * if (towardFront) s else -s).coerceIn(0f, 1f)
}

private fun DrawScope.drawBlinkers(scene: Scene) {
    MotoBlueprint.parts[MotoPart.LIGHTS].orEmpty().filter { it.blinker }.forEach { piece ->
        piece.layers.forEach { z ->
            val c = MotoBlueprint.project(piece.center, z, scene.yaw, scene.pitch)
            drawCircle(Brush.radialGradient(listOf(Amber.copy(alpha = 0.95f), Color.Transparent), c, 34f), 34f, c)
            drawCircle(Color.White, 4f, c, alpha = 0.9f)
        }
    }
}

/** Tablero digital: se prende y la barra de revoluciones sigue al acelerador. */
private fun DrawScope.drawDashboard(scene: Scene, rpm: Float) {
    inLayer(scene.cameraSide * 22f, scene) {
        val screen = Rect(688f, 174f, 718f, 190f)
        drawRect(DisplayCyan.copy(alpha = 0.25f * scene.power), screen.topLeft, screen.size)
        drawRect(
            DisplayCyan.copy(alpha = 0.95f * scene.power),
            Offset(screen.left + 2f, screen.bottom - 6f),
            Size((screen.width - 4f) * rpm.coerceIn(0f, 1f), 3.5f),
        )
    }
    val c = MotoBlueprint.project(Offset(703f, 182f), scene.cameraSide * 22f, scene.yaw, scene.pitch)
    drawCircle(Brush.radialGradient(listOf(DisplayCyan.copy(alpha = 0.35f * scene.power), Color.Transparent), c, 30f), 30f, c)
}

/** Bocanadas de humo que salen del exhosto; más seguidas y grandes al acelerar. */
private fun DrawScope.drawSmoke(yaw: Float, pitch: Float, time: Float, power: Float, rpm: Float) {
    val tip = MotoBlueprint.project(MotoBlueprint.exhaustTip, MotoBlueprint.EXHAUST_Z, yaw, pitch)
    val back = MotoBlueprint.project(MotoBlueprint.exhaustTip - Offset(150f, 0f), MotoBlueprint.EXHAUST_Z, yaw, pitch) - tip
    val speed = 0.55f + rpm * 1.6f
    // De frente el exhosto queda detrás de la moto: el humo no se ve.
    val visible = (1f - sin(Math.toRadians(yaw.toDouble())).toFloat().coerceAtLeast(0f) * 1.2f).coerceIn(0f, 1f)
    repeat(4) { i ->
        val p = (time * speed + i / 4f) % 1f
        val center = tip + Offset(back.x * p, -70f * p)
        drawCircle(Smoke, radius = (10f + p * 34f) * (1f + rpm * 0.6f), center = center, alpha = (1f - p) * (0.28f + rpm * 0.25f) * power * visible)
    }
}

private fun fitScale(size: Size): Float =
    min(size.width / MotoBlueprint.WIDTH, size.height / MotoBlueprint.HEIGHT) * 0.96f

/** Convierte un toque en pantalla a coordenadas del dibujo. */
internal fun toVirtual(tap: Offset, width: Float, height: Float, zoom: Float, focus: Offset): Offset {
    val scale = fitScale(Size(width, height)) * zoom
    return Offset((tap.x - width / 2f) / scale + focus.x, (tap.y - height / 2f) / scale + focus.y)
}

private fun DrawScope.drawHotspot(
    spot: MotoBlueprint.Hotspot,
    center: Offset,
    color: Color,
    pulse: Float,
    selected: Boolean,
    zoom: Float,
) {
    val base = 9f / sqrt(zoom)
    if (selected) {
        drawCircle(
            color,
            radius = spot.radius * 1.05f,
            center = center,
            alpha = 0.9f,
            style = Stroke(
                width = 2.5f / sqrt(zoom),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), phase = -pulse * 48f),
            ),
        )
        return
    }
    drawCircle(color, radius = base + pulse * 22f, center = center, alpha = (1f - pulse) * 0.55f)
    drawCircle(color, radius = base, center = center)
    drawCircle(Color.White, radius = base * 0.4f, center = center, alpha = 0.9f)
}
