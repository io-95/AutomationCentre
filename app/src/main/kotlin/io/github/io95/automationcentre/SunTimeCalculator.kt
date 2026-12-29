package io.github.io95.automationcentre

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

data class SunEvent(val time: Instant, val isSunrise: Boolean)

data class SunTimes(val sunrise: Instant, val sunset: Instant)

/**
 * Sunrise and sunset without network, after the NOAA solar equations.
 * Latitude is positive north, longitude positive east, both in degrees.
 */
object SunTimeCalculator {
    /** The upper edge of the sun touches the horizon, including the usual refraction. */
    private const val HORIZON_DEGREES = -0.833
    private const val MILLIS_PER_DEGREE = 86_400_000.0 / 360

    fun isDay(at: Instant, latitude: Double, longitude: Double): Boolean {
        val sun = sunAt(at)
        val hourAngle = Math.toRadians(sun.hourAngleDegrees(at, longitude))
        val lat = Math.toRadians(latitude)
        val sinAltitude = sin(lat) * sin(sun.declination) + cos(lat) * cos(sun.declination) * cos(hourAngle)
        return sinAltitude > sin(Math.toRadians(HORIZON_DEGREES))
    }

    /** Null if the sun does not rise or set on that day (polar day or night), see [isDay]. */
    fun sunTimes(date: LocalDate, zone: ZoneId, latitude: Double, longitude: Double): SunTimes? {
        val noon = date.atTime(LocalTime.NOON).atZone(zone).toInstant()
        val solarNoon = noon.plusDegrees(-sunAt(noon).hourAngleDegrees(noon, longitude))

        fun event(direction: Int): Instant? {
            var time = solarNoon
            // The sun moves on between noon and the event, three rounds settle it to the second
            repeat(3) {
                val sun = sunAt(time)
                val target = halfDayDegrees(latitude, sun.declination) ?: return null
                time = time.plusDegrees(direction * target - sun.hourAngleDegrees(time, longitude))
            }
            return time
        }

        return SunTimes(sunrise = event(-1) ?: return null, sunset = event(1) ?: return null)
    }

    /** The next sunrise or sunset, after a polar day or night possibly only in weeks. Null at the poles themselves. */
    fun nextEvent(after: Instant, zone: ZoneId, latitude: Double, longitude: Double): SunEvent? {
        val today = after.atZone(zone).toLocalDate()
        // Starts yesterday, because in the far north yesterday's sunset can be after midnight
        return (-1L..366L).asSequence()
            .mapNotNull { sunTimes(today.plusDays(it), zone, latitude, longitude) }
            .flatMap { listOf(SunEvent(it.sunrise, isSunrise = true), SunEvent(it.sunset, isSunrise = false)) }
            .firstOrNull { it.time > after }
    }

    private fun halfDayDegrees(latitude: Double, declination: Double): Double? {
        val lat = Math.toRadians(latitude)
        val cosine = sin(Math.toRadians(HORIZON_DEGREES)) / (cos(lat) * cos(declination)) - tan(lat) * tan(declination)
        return if (cosine in -1.0..1.0) Math.toDegrees(acos(cosine)) else null
    }

    /** Declination in radians, equation of time in minutes. */
    private class Sun(val declination: Double, val equationOfTime: Double) {
        /** 0 at solar noon, negative before, in -180..180. */
        fun hourAngleDegrees(at: Instant, longitude: Double): Double {
            val utcMinutes = Math.floorMod(at.toEpochMilli(), 86_400_000L) / 60_000.0
            return wrap((utcMinutes + equationOfTime) / 4 + longitude - 180)
        }
    }

    private fun sunAt(at: Instant): Sun {
        val centuries = (at.toEpochMilli() / 86_400_000.0 - 10_957.5) / 36_525 // since 2000-01-01 12:00 UTC
        val meanLongitude = Math.toRadians(280.46646 + centuries * (36_000.76983 + centuries * 0.0003032))
        val anomaly = Math.toRadians(357.52911 + centuries * (35_999.05029 - centuries * 0.0001537))
        val eccentricity = 0.016708634 - centuries * (0.000042037 + centuries * 0.0000001267)
        val center = Math.toRadians(
            sin(anomaly) * (1.914602 - centuries * (0.004817 + centuries * 0.000014)) +
                sin(2 * anomaly) * (0.019993 - centuries * 0.000101) +
                sin(3 * anomaly) * 0.000289,
        )
        val node = Math.toRadians(125.04 - 1934.136 * centuries)
        val longitude = meanLongitude + center - Math.toRadians(0.00569 + 0.00478 * sin(node))
        val obliquity = Math.toRadians(23.439291 - centuries * 0.0130042 + 0.00256 * cos(node))

        val y = tan(obliquity / 2).let { it * it }
        val equationOfTime = 4 * Math.toDegrees(
            y * sin(2 * meanLongitude) -
                2 * eccentricity * sin(anomaly) +
                4 * eccentricity * y * sin(anomaly) * cos(2 * meanLongitude) -
                0.5 * y * y * sin(4 * meanLongitude) -
                1.25 * eccentricity * eccentricity * sin(2 * anomaly),
        )
        return Sun(declination = asin(sin(obliquity) * sin(longitude)), equationOfTime = equationOfTime)
    }

    private fun wrap(degrees: Double): Double = degrees - 360 * floor((degrees + 180) / 360)

    private fun Instant.plusDegrees(degrees: Double): Instant = plusMillis((degrees * MILLIS_PER_DEGREE).toLong())
}
