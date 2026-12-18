package com.fabian.mifz150.ui.moto

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.fabian.mifz150.domain.DueState
import com.fabian.mifz150.domain.MotoPart
import com.fabian.mifz150.ui.components.dueColor
import com.fabian.mifz150.ui.theme.MiFzTheme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.sqrt

private val CenterOfMoto = Offset(MotoBlueprint.WIDTH / 2f, MotoBlueprint.HEIGHT / 2f)

/**
 * La moto dibujada con trazos de neón. Al tocar una parte, la cámara se acerca con
 * una animación de resorte y la parte se resalta con el color de su estado.
 */
@Composable
fun InteractiveMoto(
    selected: MotoPart?,
    partStates: Map<MotoPart, DueState>,
    onSelect: (MotoPart?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiFzTheme.moto
    val stateColors = DueState.entries.associateWith { dueColor(it) }
    val zoom = remember { Animatable(1f) }
    val focus = remember { Animatable(CenterOfMoto, Offset.VectorConverter) }
    val highlight = remember { Animatable(0f) }
    val currentSelected by rememberUpdatedState(selected)
    val currentOnSelect by rememberUpdatedState(onSelect)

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

    Canvas(
        modifier
            .semantics { contentDescription = "Dibujo de la moto. Toca una parte para ver su historial." }
            .pointerInput(Unit) {
                detectTapGestures { tap ->
                    val virtual = toVirtual(tap, size.width.toFloat(), size.height.toFloat(), zoom.value, focus.value)
                    val hit = MotoBlueprint.hitTest(virtual)
                    currentOnSelect(if (hit == null || hit == currentSelected) null else hit)
                }
            },
    ) {
        val scale = fitScale(size) * zoom.value
        val stroke = 3.4f / sqrt(zoom.value)
        val gradient = Brush.linearGradient(
            listOf(colors.outlineStart, colors.outlineEnd),
            start = Offset(MotoBlueprint.WIDTH, 0f),
            end = Offset(0f, MotoBlueprint.HEIGHT),
        )
        val dimmed = if (selected != null) 0.35f + 0.65f * (1f - highlight.value) else 1f

        withTransform({
            translate(size.width / 2f, size.height / 2f)
            scale(scale, scale, pivot = Offset.Zero)
            translate(-focus.value.x, -focus.value.y)
        }) {
            drawFloor(colors.floor)

            MotoBlueprint.structure.forEach { drawNeon(it, gradient, colors.glow, stroke, dimmed) }
            MotoBlueprint.parts.forEach { (part, paths) ->
                val isSelected = part == selected
                val alpha = if (isSelected) 1f else dimmed
                paths.forEach { path ->
                    if (isSelected) {
                        val tint = stateColors.getValue(partStates[part] ?: DueState.NO_INTERVAL)
                        drawPath(path, tint.copy(alpha = 0.18f * highlight.value))
                        drawNeon(path, Brush.linearGradient(listOf(tint, tint)), tint.copy(alpha = 0.4f), stroke * 1.2f, 1f)
                    } else {
                        drawNeon(path, gradient, colors.glow, stroke, alpha)
                    }
                }
            }
            drawSpokes(MotoBlueprint.rearHub, if (selected == MotoPart.REAR_WHEEL) wheelSpin else 0f, gradient, stroke, dimmed)
            drawSpokes(MotoBlueprint.frontHub, if (selected == MotoPart.FRONT_WHEEL) wheelSpin else 0f, gradient, stroke, dimmed)

            MotoBlueprint.hiddenParts.forEach { (part, paths) ->
                val isSelected = part == selected
                val tint = if (isSelected) stateColors.getValue(partStates[part] ?: DueState.NO_INTERVAL) else colors.hidden
                paths.forEach { path ->
                    if (isSelected) drawPath(path, tint.copy(alpha = 0.2f * highlight.value))
                    drawPath(
                        path,
                        tint.copy(alpha = if (isSelected) 1f else 0.8f * dimmed),
                        style = Stroke(
                            width = stroke,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
                            cap = StrokeCap.Round,
                        ),
                    )
                }
            }

            MotoBlueprint.hotspots.forEach { spot ->
                val color = stateColors.getValue(partStates[spot.part] ?: DueState.NO_INTERVAL)
                val isSelected = spot.part == selected
                if (selected == null || isSelected) {
                    drawHotspot(spot, color, pulse, isSelected, zoom.value)
                }
            }
        }
    }
}

private fun fitScale(size: Size): Float =
    min(size.width / MotoBlueprint.WIDTH, size.height / MotoBlueprint.HEIGHT) * 0.96f

/** Convierte un toque en pantalla a coordenadas del dibujo. */
internal fun toVirtual(tap: Offset, width: Float, height: Float, zoom: Float, focus: Offset): Offset {
    val scale = fitScale(Size(width, height)) * zoom
    return Offset((tap.x - width / 2f) / scale + focus.x, (tap.y - height / 2f) / scale + focus.y)
}

private fun DrawScope.drawNeon(
    path: androidx.compose.ui.graphics.Path,
    brush: Brush,
    glow: Color,
    width: Float,
    alpha: Float,
) {
    drawPath(path, glow, alpha = alpha * 0.6f, style = Stroke(width * 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(path, brush, alpha = alpha, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawSpokes(hub: Offset, degrees: Float, brush: Brush, width: Float, alpha: Float) {
    translate(hub.x, hub.y) {
        rotate(degrees, pivot = Offset.Zero) {
            drawPath(MotoBlueprint.spokes, brush, alpha = alpha, style = Stroke(width * 0.9f, cap = StrokeCap.Round))
        }
    }
}

private fun DrawScope.drawFloor(color: Color) {
    val y = MotoBlueprint.GROUND_Y
    drawOval(
        brush = Brush.radialGradient(
            listOf(color, Color.Transparent),
            center = Offset(MotoBlueprint.WIDTH / 2f, y),
            radius = 420f,
        ),
        topLeft = Offset(80f, y - 22f),
        size = Size(840f, 44f),
    )
    drawLine(
        Brush.horizontalGradient(listOf(Color.Transparent, color.copy(alpha = 1f), Color.Transparent), 40f, 960f),
        Offset(40f, y),
        Offset(960f, y),
        strokeWidth = 2f,
    )
}

private fun DrawScope.drawHotspot(
    spot: MotoBlueprint.Hotspot,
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
            center = spot.center,
            alpha = 0.9f,
            style = Stroke(
                width = 2.5f / sqrt(zoom),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), phase = -pulse * 48f),
            ),
        )
        return
    }
    drawCircle(color, radius = base + pulse * 22f, center = spot.center, alpha = (1f - pulse) * 0.55f)
    drawCircle(color, radius = base, center = spot.center)
    drawCircle(Color.White, radius = base * 0.4f, center = spot.center, alpha = 0.9f)
}
