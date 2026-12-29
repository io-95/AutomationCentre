package io.github.io95.automationcentre

import android.content.Context
import java.text.Normalizer
import java.util.Locale
import kotlin.math.cos
import kotlin.math.hypot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class City(
    val name: String,
    /** For example "Munich" for "München", empty if there is none. */
    val otherName: String,
    val countryCode: String,
    /** Next big city, only filled if the country has several cities of this name. */
    val near: String,
    val latitude: Double,
    val longitude: Double,
) {
    val country: String get() = Locale.Builder().setRegion(countryCode).build().getDisplayCountry(Locale.GERMAN)

    internal val searchText = " ${normalize(name)} ${normalize(otherName)}"
}

/** All cities above 15,000 inhabitants, largest first, from assets/cities.tsv (see tools/make_cities.py). */
class Cities private constructor(private val all: List<City>) {
    /** Cities with a word starting with [query], ignoring case and accents. */
    fun search(query: String, limit: Int = 30): List<City> {
        val start = " ${normalize(query)}"
        if (start.isBlank()) return emptyList()
        // "Ber" shows Berlin and Bergen before São Bernardo do Campo
        return all.filter { start in it.searchText }.sortedByDescending { it.searchText.startsWith(start) }.take(limit)
    }

    /** The largest city within 10 km, so that it says "Berlin" and not the name of a district, else the nearest. */
    fun nearest(latitude: Double, longitude: Double): City {
        val shrink = cos(Math.toRadians(latitude))
        fun kilometres(city: City) = KILOMETRES_PER_DEGREE * hypot(
            city.latitude - latitude,
            Math.IEEEremainder(city.longitude - longitude, 360.0) * shrink,
        )
        return all.firstOrNull { kilometres(it) < 10 } ?: all.minBy(::kilometres)
    }

    companion object {
        private const val KILOMETRES_PER_DEGREE = 111.2

        suspend fun load(context: Context): Cities = withContext(Dispatchers.IO) {
            context.assets.open("cities.tsv").bufferedReader().useLines { lines ->
                Cities(
                    lines.map {
                        val (name, otherName, country, near, latitude) = it.split('\t')
                        City(name, otherName, country, near, latitude.toDouble(), it.substringAfterLast('\t').toDouble())
                    }.toList(),
                )
            }
        }
    }
}

private val Accents = Regex("\\p{M}+")
private val Separators = Regex("[^\\p{L}\\p{N}]+")

private fun normalize(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD).replace(Accents, "").replace(Separators, " ").trim().lowercase()
