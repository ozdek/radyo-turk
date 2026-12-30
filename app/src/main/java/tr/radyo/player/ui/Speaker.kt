package tr.radyo.player.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import kotlin.math.cos
import kotlin.math.sin

/** 0..1 and back again while [on]; still otherwise. */
@Composable
internal fun beat(on: Boolean): State<Float> =
    if (!on) remember { mutableFloatStateOf(0f) }
    else rememberInfiniteTransition(label = "beat").animateFloat(0f, 1f, infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "beat")

/**
 * A loudspeaker turned a little to its right, so that its basket and magnet show behind it; mirrored, it faces
 * the other way. While [beat] moves, its cone thumps. It is drawn on a square 132 units wide.
 */
@Composable
internal fun Speaker(size: Dp, beat: State<Float>, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        // Read while drawing, so that a beat redraws the speaker and nothing else.
        val b = beat.value
        scale(this.size.minDimension / 132f, pivot = Offset.Zero) {
            // Its shadow on the card.
            oval(Brush.radialGradient(0.6f to Color.Black.copy(alpha = 0.35f), 1f to Color.Transparent, center = Offset(72f, 82f), radius = 60f), 72f, 82f, 60f, 60f)
            rotate(22f, Offset(68f, 68f)) {
                back()
                front()
                scale(1f + 0.07f * b, pivot = Offset(84f, 68f)) { cone() }
            }
        }
    }
}

/** The magnet, the struts of the basket and the basket's rim. */
private fun DrawScope.back() {
    oval(Color(0xFF0B0C0E), 14f, 68f, 13f, 23f)
    drawRect(shell(14f, 45f, 30f, 91f), Offset(14f, 45f), Size(16f, 46f))
    oval(silver(17f, 45f, 43f, 91f), 30f, 68f, 13f, 23f)
    oval(shell(19f, 48f, 41f, 88f), 30f, 68f, 11f, 20f)
    drawPath(Path().apply { moveTo(30f, 48f); lineTo(56f, 14f); lineTo(66f, 122f); lineTo(30f, 88f); close() }, Color(0xFF101114))
    for ((from, to) in STRUTS) {
        drawLine(Color(0xFFB9BEC4), from, to, 4.5f, StrokeCap.Round)
        drawLine(Color(0xFF44484E), from + Offset(0f, 2f), to + Offset(0f, 2f), 2f)
    }
    oval(shell(22f, 10f, 100f, 126f), 61f, 68f, 39f, 58f)
    for (degrees in intArrayOf(20, 75, 130, 230, 285, 340)) {
        val a = Math.toRadians(degrees.toDouble())
        drawCircle(Color(0xFFD5D9DD), 1.9f, Offset(58f + 36f * cos(a).toFloat(), 68f + 55f * sin(a).toFloat()))
    }
}

/** The thick black rim and the rubber surround, which stay still. */
private fun DrawScope.front() {
    oval(Color(0xFF0C0D0F), 74f, 68f, 40f, 58f)
    oval(rubber(37f, 10f, 123f, 126f), 80f, 68f, 43f, 58f)
    oval(Color(0xFF8B9198).copy(alpha = 0.7f), 80f, 68f, 42f, 57f, Stroke(1.2f))
    oval(Color(0xFF050506), 82f, 68f, 36f, 50f)
    oval(rubber(49f, 22f, 115f, 114f), 82f, 68f, 33f, 46f, Stroke(7f))
}

private fun DrawScope.cone() {
    oval(silver(56f, 29f, 112f, 107f), 84f, 68f, 28f, 39f)
    oval(Brush.radialGradient(0f to Color(0xFF2C2F34), 1f to Color(0xFF050506), center = Offset(89f, 75f), radius = 36f), 85f, 68f, 23f, 33f)
    oval(Color.Black.copy(alpha = 0.55f), 89f, 68f, 15f, 22f)
    oval(Brush.radialGradient(0f to Color(0xFF6A7077), 0.35f to Color(0xFF1C1E22), 1f to Color.Black, center = Offset(89f, 56f), radius = 33f), 93f, 68f, 14f, 20f)
    rotate(35f, Offset(89f, 60f)) { oval(Color.White.copy(alpha = 0.28f), 89f, 60f, 4f, 7f) }
}

/** An ellipse around ([x], [y]). */
private fun DrawScope.oval(color: Color, x: Float, y: Float, rx: Float, ry: Float, style: DrawStyle = Fill) =
    drawOval(color, Offset(x - rx, y - ry), Size(rx * 2, ry * 2), style = style)

private fun DrawScope.oval(brush: Brush, x: Float, y: Float, rx: Float, ry: Float, style: DrawStyle = Fill) =
    drawOval(brush, Offset(x - rx, y - ry), Size(rx * 2, ry * 2), style = style)

private fun slant(left: Float, top: Float, right: Float, bottom: Float, vararg stops: Pair<Float, Color>) =
    Brush.linearGradient(*stops, start = Offset(left, top), end = Offset(right, bottom))

private fun shell(l: Float, t: Float, r: Float, b: Float) =
    slant(l, t, r, b, 0f to Color(0xFF6B7077), 0.35f to Color(0xFF1D1F23), 0.7f to Color(0xFF3B3F45), 1f to Color(0xFF08090A))

private fun rubber(l: Float, t: Float, r: Float, b: Float) = slant(l, t, r, b, 0f to Color(0xFF55595F), 0.4f to Color(0xFF17181B), 1f to Color.Black)

private fun silver(l: Float, t: Float, r: Float, b: Float) = slant(l, t, r, b, 0f to Color(0xFF5A5F66), 0.5f to Color(0xFFC9CDD1), 1f to Color.White)

private val STRUTS = listOf(
    Offset(31f, 49f) to Offset(55f, 17f), Offset(33f, 60f) to Offset(52f, 36f),
    Offset(33f, 77f) to Offset(52f, 101f), Offset(31f, 87f) to Offset(55f, 119f),
)
