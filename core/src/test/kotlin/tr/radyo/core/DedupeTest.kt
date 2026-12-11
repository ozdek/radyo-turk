package tr.radyo.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DedupeTest {
    private fun st(id: String, name: String, url: String = "http://x/$id") =
        RadioStation(id, name, url, null, "", "TR", "MP3", 128, 0)

    @Test fun keyIgnoresCaseAccentsSpacesAndNotes() {
        val k = Dedupe.key("Power Türk")
        assertEquals(k, Dedupe.key("POWER TÜRK"))
        assertEquals(k, Dedupe.key("PowerTurk"))
        assertEquals(k, Dedupe.key("Power-Türk (128k)"))
        assertEquals(k, Dedupe.key("  power  türk [HD] "))
        assertEquals(Dedupe.key("Kral FM"), Dedupe.key("KRAL Fm"))
    }

    @Test fun differentRadiosStayDifferent() {
        assertTrue(Dedupe.key("Kral FM") != Dedupe.key("Kral Pop"))
        assertTrue(Dedupe.key("Radyo D") != Dedupe.key("Radyo"))
    }

    @Test fun keepsTheFirstAndReportsTheCopies() {
        val list = listOf(st("1", "Power Türk"), st("2", "Kral FM"), st("3", "POWER TURK"), st("4", "Power Türk (HD)"))
        val r = Dedupe.split(list, emptySet(), emptySet(), auto = true)
        assertEquals(listOf("1", "2"), r.visible.map { it.uuid })
        assertEquals(listOf("3", "4"), r.duplicates.map { it.uuid })
    }

    @Test fun sameStreamUnderAnotherNameIsACopy() {
        val list = listOf(st("1", "Radyo Bir", "https://a.b/live/"), st("2", "Radyo 1 Canlı", "http://a.b/live?x=1"))
        val r = Dedupe.split(list, emptySet(), emptySet(), true)
        assertEquals(listOf("1"), r.visible.map { it.uuid })
        assertEquals(listOf("2"), r.duplicates.map { it.uuid })
    }

    @Test fun autoOffShowsEverythingExceptHidden() {
        val list = listOf(st("1", "A"), st("2", "A"), st("3", "B"))
        val r = Dedupe.split(list, setOf("3"), emptySet(), auto = false)
        assertEquals(listOf("1", "2"), r.visible.map { it.uuid })
        assertTrue(r.duplicates.isEmpty())
    }

    @Test fun aHandHiddenStationDoesNotCountAsTheFirstCopy() {
        val list = listOf(st("1", "Power Türk"), st("2", "Power Türk"))
        val r = Dedupe.split(list, setOf("1"), emptySet(), true)
        assertEquals(listOf("2"), r.visible.map { it.uuid })
        assertTrue(r.duplicates.isEmpty())
    }

    @Test fun aForceShownCopyStaysVisible() {
        val list = listOf(st("1", "Power Türk"), st("2", "Power Türk"))
        val r = Dedupe.split(list, emptySet(), setOf("2"), true)
        assertEquals(listOf("1", "2"), r.visible.map { it.uuid })
        assertTrue(r.duplicates.isEmpty())
    }

    @Test fun nameOfOnlySymbolsIsNeverMerged() {
        val list = listOf(st("1", "***"), st("2", "---"))
        assertEquals(2, Dedupe.split(list, emptySet(), emptySet(), true).visible.size)
    }
}
