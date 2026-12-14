package tr.radyo.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CarIdsTest {
    @Test fun fixedFolders() {
        assertEquals(CarIds.Id.Root, CarIds.parse(CarIds.ROOT))
        assertEquals(CarIds.Id.Favorites, CarIds.parse(CarIds.FAVORITES))
        assertEquals(CarIds.Id.Top, CarIds.parse(CarIds.TOP))
        assertEquals(CarIds.Id.Tags, CarIds.parse(CarIds.TAGS))
        assertEquals(CarIds.Id.Countries, CarIds.parse(CarIds.COUNTRIES))
        assertEquals(CarIds.Id.AllCountries, CarIds.parse(CarIds.ALL_COUNTRIES))
    }

    @Test fun idsReadBackWhatWasBuilt() {
        assertEquals(CarIds.Id.Tag("pop"), CarIds.parse(CarIds.tag("pop")))
        assertEquals(CarIds.Id.Country("DE"), CarIds.parse(CarIds.country("DE")))
        assertEquals(CarIds.Id.CountryTags("DE"), CarIds.parse(CarIds.countryTags("DE")))
        assertEquals(CarIds.Id.CountryTag("DE", "türkü"), CarIds.parse(CarIds.countryTag("DE", "türkü")))
    }

    @Test fun everyCountryIsEmptyCode() {
        assertEquals(CarIds.Id.Country(""), CarIds.parse(CarIds.country("")))
        assertEquals(CarIds.Id.CountryTags(""), CarIds.parse(CarIds.countryTags("")))
        assertEquals(CarIds.Id.CountryTag("", "pop"), CarIds.parse(CarIds.countryTag("", "pop")))
    }

    @Test fun theSimilarPrefixesDoNotMix() {
        // "ctags:" and "ctag:" both start with "ctag"; "tags" (the folder) and "tag:" (a genre) differ by the colon.
        assertEquals(CarIds.Id.CountryTags("TR"), CarIds.parse("ctags:TR"))
        assertEquals(CarIds.Id.CountryTag("TR", "pop"), CarIds.parse("ctag:TR:pop"))
        assertEquals(CarIds.Id.Tags, CarIds.parse("tags"))
    }

    @Test fun aStationIdIsNotAFolder() {
        assertEquals(CarIds.Id.Other, CarIds.parse("96202d1e-0601-11e8-ae97-52543be04c81"))
        assertEquals(CarIds.Id.Other, CarIds.parse(""))
    }

    @Test fun quickCountriesAreRealAndStartWithTurkey() {
        assertEquals("TR", Countries.QUICK.first())
        val known = Countries.list().map { it.code }.toSet()
        assertTrue(Countries.QUICK.all { it.isEmpty() || it in known })
        assertEquals(Countries.QUICK.size, Countries.QUICK.toSet().size)
    }
}
