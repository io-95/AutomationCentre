package io.github.io95.automationcentre.ui

import android.app.Application
import android.annotation.SuppressLint
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.io95.automationcentre.AppLocation
import io.github.io95.automationcentre.AutomationCentreApp
import io.github.io95.automationcentre.Cities
import io.github.io95.automationcentre.City
import io.github.io95.automationcentre.LocationProvider
import io.github.io95.automationcentre.R
import java.time.Instant
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

class LocationViewModel(app: Application) : AndroidViewModel(app) {
    private val settings = (app as AutomationCentreApp).settings
    private val provider = LocationProvider(app)
    private val cities by lazy { viewModelScope.async { Cities.load(app) } }

    val location = settings.location

    var locating by mutableStateOf(false)
        private set

    /** Explanation in the city dialog, null while the dialog is closed. */
    @get:StringRes
    var cityDialogText by mutableStateOf<Int?>(null)
        private set

    @SuppressLint("MissingPermission") // Lint does not see that granted means just that
    fun onPermissionResult(granted: Boolean) {
        if (!granted) return chooseCity()
        if (!provider.isEnabled) {
            cityDialogText = R.string.choose_city_location_off
            return
        }
        if (locating) return
        locating = true
        viewModelScope.launch {
            val found = provider.current()
            if (found == null) {
                cityDialogText = R.string.choose_city_not_located
            } else {
                save(cities.await().nearest(found.latitude, found.longitude).name, found.latitude, found.longitude)
            }
            locating = false
        }
    }

    fun chooseCity() {
        cityDialogText = R.string.choose_city_text
    }

    fun closeCityDialog() {
        cityDialogText = null
    }

    suspend fun search(query: String): List<City> = cities.await().search(query)

    fun onCityChosen(city: City) {
        closeCityDialog()
        viewModelScope.launch { save(city.name, city.latitude, city.longitude) }
    }

    private suspend fun save(name: String, latitude: Double, longitude: Double) =
        settings.setLocation(AppLocation(name, latitude, longitude, updatedAt = Instant.now()))
}
