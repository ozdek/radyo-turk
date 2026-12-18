package tr.radyo.core

import java.text.Collator
import java.util.Locale

/** The countries to pick from, by ISO code (what radio-browser.info's `countrycode` takes). */
object Countries {
    const val DEFAULT = "TR"

    /** Empty code: every country. */
    const val ALL = ""

    data class Country(val code: String, val name: String)

    /** The countries offered first in the car, where a long list is awkward: Turkey, every country, and a few where Turkish radio is listened to. */
    val QUICK = listOf("TR", ALL, "DE", "NL", "FR", "GB", "US")

    /** Every country named in [language] (Turkish by default), sorted in that language's alphabet. */
    fun list(language: Locale = Locale.forLanguageTag("tr")): List<Country> {
        val collator = Collator.getInstance(language)
        return Locale.getISOCountries()
            .map { code -> Country(code, Locale.Builder().setRegion(code).build().getDisplayCountry(language)) }
            .filter { it.name.isNotBlank() && it.name != it.code }
            .sortedWith { a, b -> collator.compare(a.name, b.name) }
    }

    /** The menu: every country first, then Turkey (the default), then the rest. */
    fun menu(language: Locale = Locale.forLanguageTag("tr"), allName: String = "Tüm dünya"): List<Country> {
        val all = list(language)
        val turkey = all.firstOrNull { it.code == DEFAULT }
        return listOfNotNull(Country(ALL, allName), turkey) + all.filter { it.code != DEFAULT }
    }

    /** The flag emoji of a two-letter [code], or "" for anything else. */
    fun flag(code: String): String {
        val c = code.trim().uppercase()
        if (c.length != 2 || c.any { it !in 'A'..'Z' }) return ""
        return c.map { String(Character.toChars(0x1F1E6 + (it - 'A'))) }.joinToString("")
    }

    fun name(code: String, language: Locale = Locale.forLanguageTag("tr"), allName: String = "Tüm dünya"): String =
        if (code.isBlank()) allName else Locale.Builder().setRegion(code).build().getDisplayCountry(language).ifBlank { code }
}
