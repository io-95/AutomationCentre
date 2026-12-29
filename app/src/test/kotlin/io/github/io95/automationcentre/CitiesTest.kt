package io.github.io95.automationcentre

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class CitiesTest {
    private val cities = runBlocking { Cities.load(RuntimeEnvironment.getApplication()) }

    @Test
    fun findsCitiesByWordStartIgnoringCaseAndAccents() {
        val ber = cities.search("ber").map { it.name }
        assertEquals("Berlin", ber.first())
        assertTrue("$ber", ber.all { it.startsWith("Ber") })
        for (query in listOf("München", "munch", "MUNICH ")) assertEquals(query, "München", first(query))
        assertEquals("Frankfurt am Main", first("frankfurt a"))
        assertEquals("Saint-Denis", first("saint denis"))
        assertEquals("Österreich", cities.search("Wien").first().country)
    }

    @Test
    fun findsNothingForBlankOrUnknownNames() {
        for (query in listOf("", "  ", "-", "Xyzzy")) assertEquals(query, emptyList<City>(), cities.search(query))
    }

    @Test
    fun citiesOfTheSameNameCanBeToldApart() {
        val friedberg = cities.search("Friedberg").filter { it.name == "Friedberg" && it.countryCode == "DE" }
        assertEquals(setOf("Augsburg", "Frankfurt am Main"), friedberg.map { it.near }.toSet())
    }

    @Test
    fun nearestCityWorksAcrossTheDateLine() {
        assertEquals("Berlin", cities.nearest(52.52, 13.40).name)
        // Just east of the date line, Fiji lies just west of it
        assertEquals("FJ", cities.nearest(-17.0, -179.9).countryCode)
    }

    @Test
    fun coordinatesAreValid() {
        val all = cities.search("a", limit = Int.MAX_VALUE)
        assertTrue(all.size > 1000)
        assertTrue(all.all { it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0 && it.country.length > 2 })
    }

    private fun first(query: String) = cities.search(query).first().name
}
