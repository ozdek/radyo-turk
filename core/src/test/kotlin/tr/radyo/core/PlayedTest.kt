package tr.radyo.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class PlayedTest {
    private val zone = ZoneId.of("Europe/Istanbul")
    private fun t(d: Int, h: Int, m: Int = 0) = LocalDateTime.of(2026, 12, d, h, m).atZone(zone).toInstant().toEpochMilli()

    @Test fun groupsByCalendarDay() {
        val now = t(27, 0, 30)
        assertEquals(Played.Group.Today, Played.group(t(27, 0, 5), now, zone))
        assertEquals(Played.Group.Yesterday, Played.group(t(26, 23, 59), now, zone))
        assertEquals(Played.Group.Week, Played.group(t(21, 12), now, zone))
        assertEquals(Played.Group.Older, Played.group(t(20, 12), now, zone))
        assertEquals(Played.Group.Older, Played.group(0, now, zone))
        assertEquals(Played.Group.Today, Played.group(now + 90_000_000, now, zone)) // the clock was set back
    }

    @Test fun saysWhenItWasPlayed() {
        val now = t(27, 12)
        assertEquals("Az önce dinledin", Played.lastText(t(27, 11, 55), now, zone))
        assertEquals("Bugün dinledin", Played.lastText(t(27, 8), now, zone))
        assertEquals("Bu gece dinledin", Played.lastText(t(27, 1), now, zone))
        assertEquals("Dün gece dinledin", Played.lastText(t(26, 22), now, zone))
        assertEquals("Dün dinledin", Played.lastText(t(26, 10), now, zone))
        assertEquals("4 gün önce dinledin", Played.lastText(t(23, 10), now, zone))
        assertEquals("Son dinlediğin radyo", Played.lastText(0, now, zone))
    }

    @Test fun greetsByNameOrByTheTimeOfDay() {
        assertEquals("Günaydın Aykut", Played.greeting(9, " Aykut "))
        assertEquals("Günaydın", Played.greeting(9, "  "))
        assertEquals("İyi geceler", Played.greeting(2))
    }
}
