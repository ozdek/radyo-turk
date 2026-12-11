package tr.radyo.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CountriesTest {
    @Test fun menuStartsWithAllThenTurkey() {
        val m = Countries.menu()
        assertEquals("", m[0].code)
        assertEquals("Tüm dünya", m[0].name)
        assertEquals("TR", m[1].code)
        assertEquals("Türkiye", m[1].name)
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
        assertEquals("Tüm dünya", Countries.name(""))
    }
}
