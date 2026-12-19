package com.lucirte.admin.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

// Lenguaje visual de Lucirte: tarjetas editoriales en degradé espresso → rosewood → champagne,
// fondo porcelana cálida con círculos flotantes suaves en tonos pétalo/champagne y formas píldora.

val CardRadius = 20.dp
val PillShape = RoundedCornerShape(50)
val GlassCardShape = RoundedCornerShape(CardRadius)

// Degradé de marca para las tarjetas destacadas (alto contraste con texto blanco)
val LucirteGlassColors = listOf(InkEspresso, RosewoodPrimary, RosewoodDark)

/** Círculos suaves de la marca que flotan lentamente detrás de todas las pantallas. */
@Composable
fun FloatingCirclesBackground(modifier: Modifier = Modifier) {
    // Tiempo continuo por frame: un tween con reinicio haría "saltar" los círculos al volver a cero
    val time = produceState(0L) {
        val start = withFrameMillis { it }
        while (true) withFrameMillis { value = it - start }
    }
    Canvas(modifier.fillMaxSize()) {
        val ms = time.value.toFloat()
        fun osc(period: Float) = sin(ms * 2f * PI.toFloat() / period)
        val circles = listOf(
            Circle(0.20f + 0.05f * osc(8000f), 0.22f + 0.025f * osc(7000f), 133f, RosewoodPrimary, 0.09f),
            Circle(0.85f + 0.03f * osc(9000f), 0.18f + 0.035f * osc(6500f), 93f, ChampagneAccent, 0.11f),
            Circle(0.72f + 0.035f * osc(7500f), 0.44f + 0.04f * osc(8500f), 67f, RosewoodSoft, 0.45f),
            Circle(0.82f + 0.035f * osc(9500f), 0.78f + 0.035f * osc(7200f), 107f, PetalSurfaceVariant, 0.65f),
            Circle(0.24f + 0.04f * osc(8200f), 0.76f + 0.035f * osc(6800f), 60f, ChampagneAccent, 0.09f),
            Circle(0.52f + 0.025f * osc(8800f), 0.90f + 0.025f * osc(7800f), 73f, RosewoodSoft, 0.40f),
        )
        circles.forEach {
            drawCircle(
                it.color.copy(alpha = it.alpha),
                it.radius * density,
                Offset(size.width * it.x, size.height * it.y)
            )
        }
    }
}

private class Circle(val x: Float, val y: Float, val radius: Float, val color: Color, val alpha: Float)

/** Encoge levemente el elemento mientras se presiona. */
@Composable
fun Modifier.pressScale(interactionSource: MutableInteractionSource): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, spring(dampingRatio = 0.6f), label = "press")
    return scale(scale)
}

/** Relleno editorial en degradé con borde iluminado arriba-izquierda. */
fun Modifier.glassBackground(colors: List<Color> = LucirteGlassColors, radius: Dp = CardRadius): Modifier =
    drawWithCache {
        val cr = CornerRadius(radius.toPx())
        val glass = Brush.linearGradient(
            listOf(colors[0].copy(alpha = 0.92f), colors[1].copy(alpha = 0.88f), colors[2].copy(alpha = 0.92f)),
            start = Offset(0f, size.height),
            end = Offset(size.width, 0f)
        )
        val border = Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.55f), ChampagneAccent.copy(alpha = 0.35f), Color.White.copy(alpha = 0.18f)),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
        val stroke = Stroke(1.dp.toPx())
        onDrawWithContent {
            drawRoundRect(glass, cornerRadius = cr)
            drawContent()
            drawRoundRect(border, cornerRadius = cr, style = stroke)
        }
    }
