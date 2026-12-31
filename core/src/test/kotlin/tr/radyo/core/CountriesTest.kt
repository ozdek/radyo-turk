package tr.radyo.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CountriesTest {
    @Test fun menuStartsWithTurkeyThenAll() {
        val m = Countries.menu()
        assertEquals("TR", m[0].code)
        assertEquals("Türkiye", m[0].name)
        assertEquals("", m[1].code)
        assertEquals("Tüm dünya", m[1].name)
    }

    @Test fun menuHasManyCountriesWithNoDuplicates() {
        val m = Countries.menu()
        assertTrue(m.size > 200)
        assertEquals(m.size, m.map { it.code }.toSet().size)
        assertTrue(m.any { it.code == "DE" && it.name == "Almanya" })
    }

    @Test fun namesAreSortedInTurkish() {
        // Turkish alphabet: C < Ç, S < Ş, and so on.
        val names = Countries.list().map { it.name }
        assertTrue(names.indexOf("Çad") > names.indexOf("Cezayir"))
    }

    @Test fun nameOfACode() {
        assertEquals("Türkiye", Countries.name("TR"))
        assertEquals("TR", Countries.home("tr"))
        assertEquals(Countries.ALL, Countries.home("en"))
        assertEquals("Tüm dünya", Countries.name(""))
    }

    @Test fun countriesPageKeepsTurkeyFirstInBothOrders() {
        val l = listOf(NameCount("DE", 900), NameCount("AT", 100), NameCount("TR", 50), NameCount("US", 2000))
        val alpha = Countries.page(l, byCount = false).map { it.name }
        assertEquals(listOf("TR", "", "DE", "US", "AT"), alpha) // Almanya, Amerika Birleşik Devletleri, Avusturya
        val byCount = Countries.page(l, byCount = true)
        assertEquals(listOf("TR", "", "US", "DE", "AT"), byCount.map { it.name })
        assertEquals(3050, byCount[1].count)
    }
}
