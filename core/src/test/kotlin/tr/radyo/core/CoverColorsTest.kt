package tr.radyo.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class CoverColorsTest {
    private fun luminance(c: Int): Double {
        fun f(v: Int) = (v / 255.0).let { if (it <= 0.03928) it / 12.92 else ((it + 0.055) / 1.055).pow(2.4) }
        return 0.2126 * f(c shr 16 and 255) + 0.7152 * f(c shr 8 and 255) + 0.0722 * f(c and 255)
    }
    private fun contrast(a: Int, b: Int) = (maxOf(luminance(a), luminance(b)) + 0.05) / (minOf(luminance(a), luminance(b)) + 0.05)

    @Test fun textStaysReadableOnEveryColour() {
        for (h in 0..359 step 5) {
            val c = CoverColors.of(IntArray(100) { java.awt.Color.HSBtoRGB(h / 360f, 1f, 1f) })!!
            for (ground in listOf(c.ground, c.card, c.raised)) assertTrue("ink $h", contrast(0xFFFFF4EA.toInt(), ground) >= 4.5)
            assertTrue("quiet $h", contrast(c.quiet, c.card) >= 4.5)
            assertTrue("accent $h", contrast(c.accent, c.ground) >= 4.5)
        }
    }

    @Test fun takesTheMainColourAndASecondOne() {
        val purple = 0xFF8E24AA.toInt(); val orange = 0xFFFF9800.toInt()
        val c = CoverColors.of(IntArray(100) { if (it < 75) purple else orange })!!
        assertTrue((c.ground shr 8 and 255) < (c.ground and 255)) // purple: little green
        assertTrue((c.accent shr 16 and 255) > (c.accent and 255)) // orange: more red than blue
    }

    @Test fun copesWithGreyAndEmptyCovers() {
        assertEquals(CoverColors.of(IntArray(10) { 0xFF808080.toInt() }), CoverColors.of(IntArray(10) { 0xFFFFFFFF.toInt() }))
        assertNull(CoverColors.of(IntArray(10)))
    }
}
