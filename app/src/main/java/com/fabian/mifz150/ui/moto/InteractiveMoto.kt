package com.fabian.mifz150.ui.moto

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RotateLeft
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.fabian.mifz150.domain.DueState
import com.fabian.mifz150.domain.MotoPart
import com.fabian.mifz150.ui.components.dueColor
import com.fabian.mifz150.ui.theme.MiFzTheme
import com.fabian.mifz150.ui.theme.MotoColors
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private val CenterOfMoto = Offset(MotoBlueprint.PIVOT_X, MotoBlueprint.HEIGHT / 2f)
private val TailRed = Color(0xFFFF3B5C)
private val Smoke = Color(0xFF9AA4B2)

/** Qué tan visible es cada capa: el lado lejano se ve tenue, el cercano brilla. */
private const val FAR_ALPHA = 0.32f
private const val EDGE_ALPHA = 0.45f

/**
 * La moto en 3D de alambre neón. Se gira arrastrando de lado; al tocar una parte la cámara
 * se acerca con un resorte y la parte se resalta con el color de su estado. Con
 * [showControls] aparecen los botones para encenderla (farola, stop, humo y vibración) y
 * volver a la vista inicial.
 */
@Composable
fun InteractiveMoto(
    selected: MotoPart?,
    partStates: Map<MotoPart, DueState>,
    onSelect: (MotoPart?) -> Unit,
    modifier: Modifier = Modifier,
    showControls: Boolean = false,
) {
    val colors = MiFzTheme.moto
    val stateColors = DueState.entries.associateWith { dueColor(it) }
    val zoom = remember { Animatable(1f) }
    val focus = remember { Animatable(CenterOfMoto, Offset.VectorConverter) }
    val highlight = remember { Animatable(0f) }
    // Arranca girada de más y se acomoda: la presentación deja ver que es 3D.
    val yaw = remember { Animatable(MotoBlueprint.DEFAULT_YAW - 38f) }
    var engineOn by rememberSaveable { mutableStateOf(false) }
    val power by animateFloatAsState(if (engineOn) 1f else 0f, tween(600), label = "power")
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val currentSelected by rememberUpdatedState(selected)
    val currentOnSelect by rememberUpdatedState(onSelect)

    LaunchedEffect(Unit) {
        yaw.animateTo(MotoBlueprint.DEFAULT_YAW, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessVeryLow))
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
    val wheelSpin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "spin",
    )
    // Ralentí: un temblor corto y rápido, y el humo que sale del exhosto.
    val idle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(140, easing = LinearEasing), RepeatMode.Restart),
        label = "idle",
    )
    val smoke by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "smoke",
    )

    Box(modifier) {
        Canvas(
            Modifier
                .matchParentSize()
                .semantics { contentDescription = "Moto en 3D. Toca una parte para ver su historial o arrastra para girarla." }
                .pointerInput(Unit) {
                    detectTapGestures { tap ->
                        val virtual = toVirtual(
                            tap,
                            size.width.toFloat(),
                            size.height.toFloat(),
                            zoom.value,
                            MotoBlueprint.project(focus.value, 0f, yaw.value),
                        )
                        val hit = MotoBlueprint.hitTest(virtual, yaw.value)
                        if (hit != null) haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                        currentOnSelect(if (hit == null || hit == currentSelected) null else hit)
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, dragAmount ->
                        change.consume()
                        val next = (yaw.value - dragAmount * 0.28f).coerceIn(-MotoBlueprint.MAX_YAW, MotoBlueprint.MAX_YAW)
                        scope.launch { yaw.snapTo(next) }
                    }
                },
        ) {
            val view = yaw.value
            val scale = fitScale(size) * zoom.value
            val stroke = 3.4f / sqrt(zoom.value)
            val dimmed = if (selected != null) 0.35f + 0.65f * (1f - highlight.value) else 1f
            val shake = if (power > 0f) Offset(sin(idle) * 1.1f, cos(idle * 2f) * 1.4f) * power else Offset.Zero
            val camera = MotoBlueprint.project(focus.value, 0f, view)

            withTransform({
                translate(size.width / 2f, size.height / 2f)
                scale(scale, scale, pivot = Offset.Zero)
                translate(-camera.x, -camera.y)
            }) {
                drawFloor(colors.floor, view)
                if (power > 0f) drawHeadlightBeam(colors, view, power)

                translate(shake.x, shake.y) {
                    val scene = Scene(colors, stateColors, partStates, selected, highlight.value, dimmed, stroke, view, power)
                    // De atrás hacia adelante: lado lejano, aristas, lado cercano.
                    drawPieces(scene, far = true)
                    drawEdges(scene)
                    drawPieces(scene, far = false)
                    drawSpokes(MotoBlueprint.rearHub, if (selected == MotoPart.REAR_WHEEL) wheelSpin else 0f, scene)
                    drawSpokes(MotoBlueprint.frontHub, if (selected == MotoPart.FRONT_WHEEL) wheelSpin else 0f, scene)
                    if (power > 0f) {
                        drawTailLight(view, power)
                        drawSmoke(view, smoke, power)
                    }
                }

                MotoBlueprint.hotspots.forEach { spot ->
                    val color = stateColors.getValue(partStates[spot.part] ?: DueState.NO_INTERVAL)
                    val isSelected = spot.part == selected
                    if (selected == null || isSelected) {
                        drawHotspot(spot, MotoBlueprint.project(spot.center, spot.z, view), color, pulse, isSelected, zoom.value)
                    }
                }
            }
        }

        if (showControls) {
            AnimatedVisibility(
                visible = selected == null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalIconToggleButton(
                        checked = engineOn,
                        onCheckedChange = {
                            engineOn = it
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        colors = IconButtonDefaults.filledTonalIconToggleButtonColors(
                            checkedContainerColor = colors.ok.copy(alpha = 0.3f),
                            checkedContentColor = colors.ok,
                        ),
                    ) {
                        Icon(Icons.Rounded.PowerSettingsNew, if (engineOn) "Apagar la moto" else "Encender la moto")
                    }
                    FilledTonalIconButton(onClick = {
                        scope.launch { yaw.animateTo(MotoBlueprint.DEFAULT_YAW, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow)) }
                    }) {
                        Icon(Icons.Rounded.RotateLeft, "Volver a la vista inicial")
                    }
                }
            }
        }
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
    val power: Float,
) {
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
    val glowBoost = 1f + 0.4f * power

    fun tintOf(part: MotoPart) = stateColors.getValue(partStates[part] ?: DueState.NO_INTERVAL)

    fun pieces(): Sequence<Triple<MotoPart?, MotoBlueprint.Piece, Boolean>> = sequence {
        MotoBlueprint.structure.forEach { yield(Triple(null, it, false)) }
        MotoBlueprint.parts.forEach { (part, list) -> list.forEach { yield(Triple(part, it, false)) } }
        MotoBlueprint.hiddenParts.forEach { (part, list) -> list.forEach { yield(Triple(part, it, true)) } }
    }
}

/** Pinta en las coordenadas de una capa z de la moto (girada según [Scene.yaw]). */
private inline fun DrawScope.inLayer(z: Float, yaw: Float, block: DrawScope.() -> Unit) {
    val rad = Math.toRadians(yaw.toDouble())
    withTransform({
        translate(MotoBlueprint.PIVOT_X + z * sin(rad).toFloat(), -z * MotoBlueprint.PITCH)
        scale(cos(rad).toFloat(), 1f, pivot = Offset.Zero)
        translate(-MotoBlueprint.PIVOT_X, 0f)
    }, block)
}

/** Pinta un lado de la moto: el lejano (z > 0) o el cercano y el centro. */
private fun DrawScope.drawPieces(scene: Scene, far: Boolean) = with(scene) {
    pieces().forEach { (part, piece, hidden) ->
        piece.layers.filter { if (far) it > 0f else it <= 0f }.forEach { z ->
            val isSelected = part != null && part == selected
            val layerAlpha = (if (z > 0f) FAR_ALPHA else 1f) * (if (isSelected) 1f else dimmed)
            inLayer(z, yaw) {
                when {
                    hidden -> drawHidden(piece.path, if (isSelected) tintOf(part!!) else colors.hidden, isSelected, layerAlpha, scene)
                    isSelected -> {
                        val tint = tintOf(part!!)
                        drawPath(piece.path, tint.copy(alpha = 0.18f * highlight * layerAlpha))
                        drawNeon(piece.path, Brush.linearGradient(listOf(tint, tint)), tint.copy(alpha = 0.4f), stroke * 1.2f, layerAlpha)
                    }
                    else -> {
                        if (piece.solid && z <= 0f) drawPath(piece.path, solidFill, alpha = layerAlpha)
                        drawNeon(piece.path, gradient, colors.glow, stroke, layerAlpha * glowBoost.coerceAtMost(1f), glowBoost)
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawHidden(path: Path, tint: Color, selected: Boolean, alpha: Float, scene: Scene) {
    if (selected) drawPath(path, tint.copy(alpha = 0.2f * scene.highlight))
    drawPath(
        path,
        tint.copy(alpha = if (selected) alpha else 0.8f * alpha),
        style = Stroke(width = scene.stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)), cap = StrokeCap.Round),
    )
}

/** Las aristas que unen el lado izquierdo con el derecho de cada pieza. */
private fun DrawScope.drawEdges(scene: Scene) = with(scene) {
    pieces().forEach { (part, piece, _) ->
        if (piece.depth == 0f || piece.anchors.isEmpty()) return@forEach
        val isSelected = part != null && part == selected
        val color = if (isSelected) tintOf(part!!) else colors.outlineStart
        val alpha = EDGE_ALPHA * (if (isSelected) 2f else dimmed)
        piece.anchors.forEach { a ->
            drawLine(
                color,
                MotoBlueprint.project(a, -piece.depth, yaw),
                MotoBlueprint.project(a, piece.depth, yaw),
                strokeWidth = stroke * 0.8f,
                cap = StrokeCap.Round,
                alpha = alpha.coerceAtMost(1f),
            )
        }
    }
}

private fun DrawScope.drawNeon(path: Path, brush: Brush, glow: Color, width: Float, alpha: Float, glowBoost: Float = 1f) {
    drawPath(path, glow, alpha = (alpha * 0.6f * glowBoost).coerceAtMost(1f), style = Stroke(width * 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(path, brush, alpha = alpha, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawSpokes(hub: Offset, degrees: Float, scene: Scene) {
    val wheel = if (hub == MotoBlueprint.frontHub) MotoPart.FRONT_WHEEL else MotoPart.REAR_WHEEL
    val alpha = if (scene.selected == wheel) 1f else scene.dimmed
    inLayer(-MotoBlueprint.RIM_DEPTH, scene.yaw) {
        translate(hub.x, hub.y) {
            rotate(degrees, pivot = Offset.Zero) {
                drawPath(MotoBlueprint.spokes, scene.gradient, alpha = alpha, style = Stroke(scene.stroke * 0.9f, cap = StrokeCap.Round))
            }
        }
    }
}

/** La sombra en el piso se estira o se encoge según desde dónde se mire. */
private fun DrawScope.drawFloor(color: Color, yaw: Float) {
    val y = MotoBlueprint.GROUND_Y
    val rad = Math.toRadians(yaw.toDouble())
    val width = 840f * cos(rad).toFloat() + 260f * abs(sin(rad).toFloat())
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

/** Cono de luz de la farola hacia adelante. */
private fun DrawScope.drawHeadlightBeam(colors: MotoColors, yaw: Float, power: Float) {
    val tip = MotoBlueprint.project(MotoBlueprint.headlightTip, 0f, yaw)
    val reach = 520f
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
    drawCircle(
        Brush.radialGradient(listOf(Color.White.copy(alpha = 0.9f * power), Color.Transparent), tip, 46f),
        radius = 46f,
        center = tip,
    )
}

private fun DrawScope.drawTailLight(yaw: Float, power: Float) {
    val tail = MotoBlueprint.project(MotoBlueprint.tailLight, 0f, yaw)
    drawCircle(Brush.radialGradient(listOf(TailRed.copy(alpha = 0.85f * power), Color.Transparent), tail, 54f), 54f, tail)
}

/** Tres bocanadas de humo que salen del exhosto y se desvanecen hacia atrás. */
private fun DrawScope.drawSmoke(yaw: Float, progress: Float, power: Float) {
    val tip = MotoBlueprint.project(MotoBlueprint.exhaustTip, MotoBlueprint.EXHAUST_Z, yaw)
    repeat(3) { i ->
        val p = (progress + i / 3f) % 1f
        val center = tip + Offset(-p * 150f, -p * 70f)
        drawCircle(Smoke, radius = 10f + p * 34f, center = center, alpha = (1f - p) * 0.32f * power)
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
