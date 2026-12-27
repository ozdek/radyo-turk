package tr.radyo.core

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** The player's colours, taken from a cover's pixels. Always a dark ground with light text on it, so the text stays readable. */
object CoverColors {
    /** ARGB colours. */
    data class Set(val ground: Int, val card: Int, val raised: Int, val quiet: Int, val accent: Int)

    private const val BINS = 24

    /** [pixels] in ARGB (a small copy of the cover is enough); null when it holds nothing to go by. */
    fun of(pixels: IntArray): Set? {
        val weight = DoubleArray(BINS)
        val hueSum = DoubleArray(BINS)
        var seen = 0
        var total = 0.0
        for (p in pixels) {
            if ((p ushr 24) < 128) continue
            seen++
            val (h, s, v) = hsv(p)
            // Greys, near-black and near-white say little about a cover's colour.
            if (s < 0.18 || v < 0.15) continue
            val w = s * v
            val b = (h / 360.0 * BINS).toInt().coerceIn(0, BINS - 1)
            weight[b] += w
            hueSum[b] += h * w
            total += w
        }
        if (seen == 0) return null
        // A black and white cover: a neutral ground, the app's orange on it.
        if (total < seen * 0.02) return set(210.0, 0.12, 25.0)
        val main = weight.indices.maxBy { weight[it] }
        val hue = hueSum[main] / weight[main]
        val second = weight.indices.filter { weight[it] >= total * 0.08 }
            .map { it to hueSum[it] / weight[it] }
            .filter { distance(it.second, hue) >= 50 }
            .maxByOrNull { weight[it.first] }?.second
        return set(hue, 0.6, second ?: hue)
    }

    private fun set(hue: Double, sat: Double, accent: Double) = Set(
        ground = argb(hue, sat, 0.20), card = argb(hue, sat * 0.95, 0.30), raised = argb(hue, sat * 0.85, 0.41),
        quiet = argb(hue, sat * 0.28, 0.86), accent = argb(accent, 0.45, 1.0),
    )

    private fun distance(a: Double, b: Double): Double = abs(a - b).let { min(it, 360 - it) }

    private fun hsv(p: Int): Triple<Double, Double, Double> {
        val r = (p shr 16 and 255) / 255.0; val g = (p shr 8 and 255) / 255.0; val b = (p and 255) / 255.0
        val hi = max(r, max(g, b)); val lo = min(r, min(g, b)); val d = hi - lo
        val h = when {
            d == 0.0 -> 0.0
            hi == r -> 60 * (((g - b) / d + 6) % 6)
            hi == g -> 60 * ((b - r) / d + 2)
            else -> 60 * ((r - g) / d + 4)
        }
        return Triple(h, if (hi == 0.0) 0.0 else d / hi, hi)
    }

    private fun argb(h: Double, s: Double, v: Double): Int {
        val c = v * s; val x = c * (1 - abs((h / 60) % 2 - 1)); val m = v - c
        val (r, g, b) = when ((h / 60).toInt() % 6) {
            0 -> Triple(c, x, 0.0); 1 -> Triple(x, c, 0.0); 2 -> Triple(0.0, c, x)
            3 -> Triple(0.0, x, c); 4 -> Triple(x, 0.0, c); else -> Triple(c, 0.0, x)
        }
        fun u(d: Double) = ((d + m) * 255 + 0.5).toInt().coerceIn(0, 255)
        return (255 shl 24) or (u(r) shl 16) or (u(g) shl 8) or u(b)
    }
}
