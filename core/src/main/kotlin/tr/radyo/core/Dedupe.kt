package tr.radyo.core

import java.text.Normalizer
import java.util.Locale

/**
 * The directory lists some radios twice (two entries, same name or same stream). This finds them: the first one in the
 * list, which is the most listened, stays; later copies are the duplicates.
 */
object Dedupe {
    private val TR = Locale.forLanguageTag("tr")
    private val MARKS = Regex("\\p{Mn}+")
    private val BRACKETS = Regex("\\([^)]*\\)|\\[[^]]*]")
    private val NOT_ALNUM = Regex("[^\\p{L}\\p{N}]+")

    /** A name reduced to what makes radios the same: no case, accents, spaces, punctuation or "(128k)" notes. */
    fun key(name: String): String {
        val noNotes = BRACKETS.replace(name, " ")
        val lower = noNotes.lowercase(TR).replace('ı', 'i')
        val plain = MARKS.replace(Normalizer.normalize(lower, Normalizer.Form.NFD), "")
        return NOT_ALNUM.replace(plain, "")
    }

    /** A stream link reduced to host and path: same radio over http or https, with or without a trailing slash. */
    fun urlKey(url: String): String =
        url.trim().lowercase(Locale.ROOT).substringAfter("://").trimEnd('/').substringBefore('?')

    data class Split(val visible: List<RadioStation>, val duplicates: List<RadioStation>)

    /**
     * [hidden]: ids the listener hid by hand (never shown, and they don't count as "the first copy").
     * [forceShown]: duplicates the listener chose to show. [auto]: whether duplicates are hidden at all.
     */
    fun split(stations: List<RadioStation>, hidden: Set<String>, forceShown: Set<String>, auto: Boolean): Split {
        val names = HashSet<String>()
        val links = HashSet<String>()
        val visible = ArrayList<RadioStation>()
        val duplicates = ArrayList<RadioStation>()
        for (s in stations) {
            if (s.uuid in hidden) continue
            if (!auto) { visible += s; continue }
            val nameKey = key(s.name)
            val linkKey = urlKey(s.url)
            val seen = (nameKey.isNotEmpty() && nameKey in names) || (linkKey.isNotEmpty() && linkKey in links)
            if (nameKey.isNotEmpty()) names += nameKey
            if (linkKey.isNotEmpty()) links += linkKey
            if (!seen || s.uuid in forceShown) visible += s else duplicates += s
        }
        return Split(visible, duplicates)
    }
}
