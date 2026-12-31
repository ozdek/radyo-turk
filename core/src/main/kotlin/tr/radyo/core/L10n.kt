package tr.radyo.core

import java.util.Locale

/**
 * The app's words in other languages. The code is written in Turkish: [tx] looks the Turkish text up in `resources/lang/` and
 * falls back to it, so Turkish needs no table. A test fails when a text is missing from any language.
 */
object L10n {
    /** The languages offered, each written in itself. */
    val LANGUAGES = linkedMapOf(
        "tr" to "Türkçe", "en" to "English", "de" to "Deutsch", "fr" to "Français", "es" to "Español",
        "pt" to "Português", "it" to "Italiano", "ru" to "Русский", "ar" to "العربية", "hi" to "हिन्दी", "id" to "Bahasa Indonesia", "ja" to "日本語", "ko" to "한국어", "zh" to "中文",
    )

    /** The tables: several files only to keep each one readable. */
    val FILES = listOf("1.txt", "2.txt", "3.txt", "4.txt")

    @Volatile
    var code = "tr"
        private set

    @Volatile
    private var table: Map<String, String> = emptyMap()

    val locale: Locale get() = Locale.forLanguageTag(code)

    val rightToLeft: Boolean get() = code == "ar"

    fun use(language: String) {
        val next = if (language in LANGUAGES) language else "en"
        table = if (next == "tr") emptyMap() else all().mapNotNull { (key, words) -> words[next]?.let { key to it } }.toMap()
        code = next
    }

    /**
     * The language to show when the user has not picked one. In Turkey the app stays Turkish even on a device set to another
     * language (Fire TV offers no Turkish); elsewhere it follows the device, and English if the device's language is not offered.
     */
    fun automatic(deviceLanguage: String, timeZone: String): String = when {
        deviceLanguage == "in" -> automatic("id", timeZone)   // Android's old code for Indonesian
        deviceLanguage == "tr" || timeZone == "Europe/Istanbul" || timeZone == "Asia/Istanbul" -> "tr"
        deviceLanguage in LANGUAGES -> deviceLanguage
        else -> "en"
    }

    fun translate(text: String): String = table[text] ?: text.substringBefore('|')   // "|x" tells apart two meanings of one Turkish word

    /** Turkish text → (language → translation). A block is `= Turkish`, then one `xx translation` line per language. */
    fun all(): Map<String, Map<String, String>> {
        val out = LinkedHashMap<String, MutableMap<String, String>>()
        for (file in FILES) {
            val lines = L10n::class.java.getResourceAsStream("/lang/$file")?.bufferedReader()?.use { it.readLines() } ?: continue
            var current: MutableMap<String, String>? = null
            for (line in lines) {
                if (line.startsWith("= ")) current = out.getOrPut(unescape(line.substring(2))) { LinkedHashMap() }
                else if (line.length > 3 && line[2] == ' ') current?.put(line.substring(0, 2), unescape(line.substring(3)))
            }
        }
        return out
    }

    private fun unescape(s: String) = s.replace("\\n", "\n")
}

/** [text] in the app's language; with [args], `%1$s`-style places are filled in (and a literal percent is `%%`). */
fun tx(text: String, vararg args: Any?): String = L10n.translate(text).let { if (args.isEmpty()) it else String.format(L10n.locale, it, *args) }

/** Marks a text kept in a list or constant, to be passed to [tx] where it is shown. */
fun key(text: String): String = text
