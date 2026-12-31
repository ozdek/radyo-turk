package tr.radyo.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Saying when something was listened to. Times are epoch millis; 0 is "not known" (kept before times were). */
object Played {
    enum class Group(val label: String) { Today(key("Bugün")), Yesterday(key("Dün")), Week(key("Bu hafta")), Older(key("Daha önce")) }

    fun group(at: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): Group {
        if (at <= 0) return Group.Older
        return when (days(at, now, zone)) {
            in Long.MIN_VALUE..0 -> Group.Today
            1L -> Group.Yesterday
            in 2L..6L -> Group.Week
            else -> Group.Older
        }
    }

    /** "Dün gece dinledin" and the like, for the card that carries on with the last radio. */
    fun lastText(at: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        if (at <= 0) return tx("Son dinlediğin radyo")
        if (now - at in 0 until 10 * 60_000L) return tx("Az önce dinledin")
        val hour = Instant.ofEpochMilli(at).atZone(zone).hour
        val d = days(at, now, zone)
        return when {
            d <= 0 && hour < 5 -> tx("Bu gece dinledin")
            d <= 0 -> tx("Bugün dinledin")
            d == 1L && hour >= 20 -> tx("Dün gece dinledin")
            d == 1L -> tx("Dün dinledin")
            d < 30 -> tx("%1\$s gün önce dinledin", d)
            else -> tx("Son dinlediğin radyo")
        }
    }

    /** The line at the top of the home page, by the time of day, with the listener's [name] when they gave one. */
    fun greeting(hour: Int, name: String = ""): String {
        val word = when (hour) { in 5..11 -> tx("Günaydın"); in 12..17 -> tx("İyi günler"); in 18..22 -> tx("İyi akşamlar"); else -> tx("İyi geceler") }
        return if (name.isBlank()) word else word + " " + name.trim()
    }

    private fun days(at: Long, now: Long, zone: ZoneId): Long = ChronoUnit.DAYS.between(date(at, zone), date(now, zone))
    private fun date(ms: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
}
