package tr.radyo.core

/**
 * The genre buttons of the app and the tags radio-browser.info files stations under. Turkish radios are tagged in Turkish or
 * in English ("klasik" or "classical", "haber" or "news"), so one button asks for every tag that means it.
 */
object Tags {
    private val SAME: Map<String, List<String>> = mapOf(
        "klasik" to listOf("klasik", "classical"),
        "haber" to listOf("haber", "news"),
        "türkü" to listOf("türkü", "turku"),
        "dini" to listOf("dini", "religious", "islamic"),
        "spor" to listOf("spor", "sports"),
    )

    /** The tags to ask for when [tag] is chosen; just the tag itself for the others. Empty for no tag. */
    fun asked(tag: String): List<String> {
        val t = tag.trim().lowercase(java.util.Locale.forLanguageTag("tr"))
        if (t.isEmpty()) return emptyList()
        return SAME[t] ?: listOf(t)
    }
}
