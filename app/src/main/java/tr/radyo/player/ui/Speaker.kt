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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import kotlin.math.cos
import kotlin.math.sin

/** 0..1 and back again while [on]; still otherwise. */
@Composable
internal fun beat(on: Boolean): State<Float> =
    if (!on) remember { mutableFloatStateOf(0f) }
    else rememberInfiniteTransition(label = "beat").animateFloat(0f, 1f, infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "beat")

/** A loudspeaker seen from the front. While [playing], its cone thumps and rings leave it. */
@Composable
internal fun Speaker(size: Dp, playing: Boolean, beat: State<Float>, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        // Read while drawing, so that a beat redraws the speaker and nothing else.
        val b = beat.value
        val r = this.size.minDimension / 2 * 0.9f
        if (playing) {
            drawCircle(Color.White.copy(alpha = 0.55f - 0.3f * b), r * (1.04f + 0.05f * b), style = Stroke(r * 0.035f))
            drawCircle(Color.White.copy(alpha = 0.25f - 0.2f * b), r * (1.1f + 0.08f * b), style = Stroke(r * 0.03f))
        }
        drawCircle(Color.Black.copy(alpha = 0.28f), r, center + Offset(0f, r * 0.05f))
        drawCircle(metal(r), r)
        drawCircle(Color(0xFF17191D), r * 0.93f)
        for (i in 0..3) {
            val a = Math.toRadians(45.0 + 90 * i)
            drawCircle(Color(0xFFCFD3D7), r * 0.047f, center + Offset(cos(a).toFloat(), sin(a).toFloat()) * (r * 0.87f))
        }
        drawCircle(Color(0xFF050506), r * 0.77f, style = Stroke(r * 0.125f))
        drawCircle(Color(0xFF3A3E44), r * 0.79f, style = Stroke(r * 0.027f))
        scale(1f + 0.06f * b) { cone(r) }
    }
}

private fun DrawScope.cone(r: Float) {
    drawCircle(metal(r * 0.66f), r * 0.66f)
    drawCircle(Color(0xFF1B1D21), r * 0.54f)
    drawCircle(
        Brush.radialGradient(0f to Color(0xFF4A4F55), 0.55f to Color(0xFF14161A), 1f to Color.Black, center = center - Offset(r * 0.08f, r * 0.12f), radius = r * 0.56f),
        r * 0.38f,
    )
    drawCircle(Color.White.copy(alpha = 0.22f), r * 0.09f, center - Offset(r * 0.15f, r * 0.17f))
}

private fun DrawScope.metal(r: Float) = Brush.linearGradient(
    0f to Color.White, 0.45f to Color(0xFF8D939A), 0.7f to Color(0xFFE8EAEC), 1f to Color(0xFF5D636A),
    start = center - Offset(r, r), end = center + Offset(r, r),
)
