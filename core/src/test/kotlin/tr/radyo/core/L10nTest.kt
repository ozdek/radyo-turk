package tr.radyo.core

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class L10nTest {
    @After fun turkish() = L10n.use("tr")

    /** Every text handed to tx() or key() anywhere in the app. */
    private fun texts(): Set<String> {
        val call = Regex("""\b(?:tx|key)\(\s*"((?:\\.|[^"\\])*)"""")
        return listOf("src/main/kotlin", "../app/src/main/java").flatMap { File(it).walk().filter { f -> f.extension == "kt" && f.name != "L10n.kt" }.toList() }
            .flatMap { call.findAll(it.readText()).map { m -> m.groupValues[1].replace("\\$", "$").replace("\\\"", "\"").replace("\\n", "\n") } }
            .toSet()
    }

    @Test fun everyTextIsInEveryLanguage() {
        val tables = L10n.all()
        val texts = texts()
        assertTrue("found the sources", texts.size > 300)
        val places = Regex("""%\d\${'$'}s""")
        val problems = texts.flatMap { text ->
            (L10n.LANGUAGES.keys - "tr").mapNotNull { language ->
                val words = tables[text]?.get(language)
                when {
                    words == null -> "$language is missing: $text"
                    places.findAll(words).map { it.value }.sorted().toList() != places.findAll(text).map { it.value }.sorted().toList() -> "$language has other places: $text"
                    else -> null
                }
            }
        }
        assertEquals(emptyList<String>(), problems)
    }

    @Test fun offersFourteenLanguages() = assertEquals(14, L10n.LANGUAGES.size)

    @Test fun translatesAndFallsBack() {
        L10n.use("en")
        assertEquals("Favorites", tx("Favoriler"))
        assertEquals("Version 2", tx("Sürüm %1\$s", 2))
        assertEquals("Light", tx("Açık|tema"))
        assertEquals("Downloading… 40%", tx("İndiriliyor… %%%1\$s", 40))
        assertEquals("not in the table", tx("not in the table"))
        L10n.use("tr")
        assertEquals("Açık", tx("Açık|tema"))
        assertEquals("İndiriliyor… %40", tx("İndiriliyor… %%%1\$s", 40))
    }

    @Test fun picksALanguageForTheDevice() {
        assertEquals("tr", L10n.automatic("tr", "Europe/Berlin"))
        assertEquals("tr", L10n.automatic("en", "Europe/Istanbul"))
        assertEquals("de", L10n.automatic("de", "Europe/Berlin"))
        assertEquals("ja", L10n.automatic("ja", "Asia/Tokyo"))
        assertEquals("id", L10n.automatic("in", "Asia/Jakarta"))
        assertEquals("en", L10n.automatic("sv", "Europe/Stockholm"))
    }
}
