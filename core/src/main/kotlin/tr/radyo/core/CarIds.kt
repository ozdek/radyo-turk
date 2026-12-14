package tr.radyo.core

/** The ids of the folders in the car's media list (Android Auto): what each one is and how to read it back. */
object CarIds {
    const val ROOT = "root"
    const val FAVORITES = "favorites"
    const val TOP = "top"
    const val TAGS = "tags"
    const val COUNTRIES = "countries"
    const val ALL_COUNTRIES = "allcountries"

    private const val TAG = "tag:"
    private const val COUNTRY = "country:"
    private const val COUNTRY_TAGS = "ctags:"
    private const val COUNTRY_TAG = "ctag:"

    fun tag(tag: String) = TAG + tag
    fun country(code: String) = COUNTRY + code
    fun countryTags(code: String) = COUNTRY_TAGS + code
    fun countryTag(code: String, tag: String) = "$COUNTRY_TAG$code:$tag"

    sealed interface Id {
        data object Root : Id
        data object Favorites : Id
        data object Top : Id
        data object Tags : Id
        data object Countries : Id
        data object AllCountries : Id
        data class Tag(val tag: String) : Id
        /** A country's folder; [code] empty means every country. */
        data class Country(val code: String) : Id
        data class CountryTags(val code: String) : Id
        data class CountryTag(val code: String, val tag: String) : Id
        /** Not a folder: a station's id, or nothing known. */
        data object Other : Id
    }

    fun parse(id: String): Id = when {
        id == ROOT -> Id.Root
        id == FAVORITES -> Id.Favorites
        id == TOP -> Id.Top
        id == TAGS -> Id.Tags
        id == COUNTRIES -> Id.Countries
        id == ALL_COUNTRIES -> Id.AllCountries
        id.startsWith(TAG) -> Id.Tag(id.removePrefix(TAG))
        id.startsWith(COUNTRY_TAGS) -> Id.CountryTags(id.removePrefix(COUNTRY_TAGS))
        id.startsWith(COUNTRY_TAG) -> id.removePrefix(COUNTRY_TAG).let { Id.CountryTag(it.substringBefore(':'), it.substringAfter(':', "")) }
        id.startsWith(COUNTRY) -> Id.Country(id.removePrefix(COUNTRY))
        else -> Id.Other
    }
}
