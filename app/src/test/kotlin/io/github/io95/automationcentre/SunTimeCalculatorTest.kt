package io.github.io95.automationcentre

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SunTimeCalculatorTest {
    private class Place(val latitude: Double, val longitude: Double, zone: String) {
        val zone: ZoneId = ZoneId.of(zone)
        fun sunTimes(date: LocalDate) = SunTimeCalculator.sunTimes(date, zone, latitude, longitude)
        fun isDay(at: Instant) = SunTimeCalculator.isDay(at, latitude, longitude)
    }

    private val berlin = Place(52.52, 13.405, "Europe/Berlin")
    private val quito = Place(0.0, -78.5, "America/Guayaquil")
    private val sydney = Place(-33.87, 151.21, "Australia/Sydney")
    private val kiritimati = Place(1.87, -157.4, "Pacific/Kiritimati") // UTC+14 although its longitude suggests UTC-10
    private val tromso = Place(69.65, 18.96, "Europe/Oslo")

    // Published by the US Naval Observatory, https://aa.usno.navy.mil/api/rstt/oneday
    @Test
    fun matchesPublishedTimes() {
        assertSunTimes(berlin, "2026-06-21", "2026-06-21T02:43:00Z", "2026-06-21T19:33:00Z")
        assertSunTimes(berlin, "2026-12-21", "2026-12-21T07:15:00Z", "2026-12-21T14:54:00Z")
        assertSunTimes(quito, "2026-03-20", "2026-03-20T11:18:00Z", "2026-03-20T23:25:00Z")
        // Only one event of the USNO's UTC day belongs to each local day in Sydney
        assertClose("2026-12-21T09:05:00Z", sydney.sunTimes(LocalDate.parse("2026-12-21"))!!.sunset)
        assertClose("2026-12-21T18:41:00Z", sydney.sunTimes(LocalDate.parse("2026-12-22"))!!.sunrise)
    }

    @Test
    fun polarDayAndPolarNightHaveNoSunTimes() {
        assertNull(tromso.sunTimes(LocalDate.parse("2026-06-21")))
        assertNull(tromso.sunTimes(LocalDate.parse("2026-12-21")))
        for (hour in 0..23) {
            assertTrue(tromso.isDay(Instant.parse("2026-06-21T00:00:00Z").plus(Duration.ofHours(hour.toLong()))))
            assertFalse(tromso.isDay(Instant.parse("2026-12-21T00:00:00Z").plus(Duration.ofHours(hour.toLong()))))
        }
    }

    /** Runs over both clock changes and the turn of the year. */
    @Test
    fun everyDayHasItsOwnSunTimesAndIsDayAgrees() {
        val minute = Duration.ofMinutes(1)
        for (place in listOf(berlin, quito, sydney, kiritimati)) {
            var previous: SunTimes? = null
            for (day in 0L..370L) {
                val date = LocalDate.parse("2026-01-01").plusDays(day)
                val times = place.sunTimes(date)!!

                assertEquals(date, times.sunrise.atZone(place.zone).toLocalDate())
                assertEquals(date, times.sunset.atZone(place.zone).toLocalDate())
                previous?.let {
                    val step = Duration.between(it.sunrise, times.sunrise).minusDays(1).abs()
                    assertTrue("$date jumps by $step", step < Duration.ofMinutes(4))
                }
                previous = times

                assertFalse(place.isDay(times.sunrise - minute))
                assertTrue(place.isDay(times.sunrise + minute))
                assertTrue(place.isDay(times.sunset - minute))
                assertFalse(place.isDay(times.sunset + minute))
            }
        }
    }

    @Test
    fun nextEventIsTheFollowingSunriseOrSunset() {
        fun next(place: Place, after: String) =
            SunTimeCalculator.nextEvent(Instant.parse(after), place.zone, place.latitude, place.longitude)!!

        val today = berlin.sunTimes(LocalDate.parse("2026-12-21"))!!
        val tomorrow = berlin.sunTimes(LocalDate.parse("2026-12-22"))!!
        assertEquals(SunEvent(today.sunrise, isSunrise = true), next(berlin, "2026-12-21T00:00:00Z"))
        assertEquals(SunEvent(today.sunset, isSunrise = false), next(berlin, "2026-12-21T12:00:00Z"))
        assertEquals(SunEvent(tomorrow.sunrise, isSunrise = true), next(berlin, "2026-12-21T20:00:00Z"))

        // At the very moment of an event the other one follows, so the wallpaper switches exactly then
        assertEquals(today.sunset, next(berlin, today.sunrise.toString()).time)
        assertEquals(tomorrow.sunrise, next(berlin, today.sunset.toString()).time)

        // The polar night in Tromsø ends in the middle of January
        val afterPolarNight = next(tromso, "2026-12-21T12:00:00Z")
        assertTrue(afterPolarNight.isSunrise)
        assertEquals("2027-01", afterPolarNight.time.toString().take(7))

        assertNull(SunTimeCalculator.nextEvent(Instant.parse("2026-12-21T12:00:00Z"), berlin.zone, 90.0, 0.0))
    }

    private fun assertSunTimes(place: Place, date: String, sunrise: String, sunset: String) {
        val times = place.sunTimes(LocalDate.parse(date))!!
        assertClose(sunrise, times.sunrise)
        assertClose(sunset, times.sunset)
    }

    private fun assertClose(expected: String, actual: Instant) {
        val difference = Duration.between(Instant.parse(expected), actual).abs()
        assertTrue("expected $expected but was $actual", difference <= Duration.ofMinutes(2))
    }
}
