package io.github.io95.automationcentre

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.File
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Where the sun times are calculated for, [name] is the city or the one closest to the device. */
data class AppLocation(val name: String, val latitude: Double, val longitude: Double, val updatedAt: Instant)

/** Only for the app itself, the wallpaper follows the sun. */
enum class AppDesign { SYSTEM, LIGHT, DARK }

class SettingsRepository(context: Context) {
    /** Device-protected, so the wallpaper can read it after a restart before the first unlock. */
    private val store = PreferenceDataStoreFactory.create {
        File(context.createDeviceProtectedStorageContext().filesDir, "settings.preferences_pb")
    }

    /** Null until the user has shared the location or chosen a city. */
    val location: Flow<AppLocation?> = store.data.map { settings ->
        AppLocation(
            name = settings[LOCATION_NAME] ?: return@map null,
            latitude = settings[LATITUDE] ?: return@map null,
            longitude = settings[LONGITUDE] ?: return@map null,
            updatedAt = Instant.ofEpochMilli(settings[LOCATION_UPDATED_AT] ?: return@map null),
        )
    }

    suspend fun setLocation(location: AppLocation) {
        store.edit { settings ->
            settings[LOCATION_NAME] = location.name
            settings[LATITUDE] = location.latitude
            settings[LONGITUDE] = location.longitude
            settings[LOCATION_UPDATED_AT] = location.updatedAt.toEpochMilli()
            settings[LOCATION_ZONE] = ZoneId.systemDefault().id
        }
    }

    /** True if the device has left the time zone that the location was set in, and the user wants to be asked. */
    fun asksForLocation(zone: ZoneId): Flow<Boolean> = store.data.map { settings ->
        val known = settings[LOCATION_ZONE]
        (settings[ASK_ON_ZONE_CHANGE] ?: true) && known != null && known != zone.id
    }

    /** The user wants to keep the location in [zone], so the next question comes after the next change. */
    suspend fun keepLocationIn(zone: ZoneId) {
        store.edit { it[LOCATION_ZONE] = zone.id }
    }

    val appDesign: Flow<AppDesign> = store.data.map { settings ->
        AppDesign.entries.find { it.name == settings[APP_DESIGN] } ?: AppDesign.SYSTEM
    }

    suspend fun setAppDesign(design: AppDesign) {
        store.edit { it[APP_DESIGN] = design.name }
    }

    /** Whether to ask for a new location after a change of the time zone. */
    val askOnZoneChange: Flow<Boolean> = store.data.map { it[ASK_ON_ZONE_CHANGE] ?: true }

    suspend fun setAskOnZoneChange(ask: Boolean) {
        store.edit { it[ASK_ON_ZONE_CHANGE] = ask }
    }

    /** The introduction only appears until the user has gone through it once. */
    val onboardingDone: Flow<Boolean> = store.data.map { it[ONBOARDING_DONE] ?: false }

    suspend fun setOnboardingDone() {
        store.edit { it[ONBOARDING_DONE] = true }
    }

    private companion object {
        val LOCATION_NAME = stringPreferencesKey("locationName")
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val LOCATION_UPDATED_AT = longPreferencesKey("locationUpdatedAt")
        val LOCATION_ZONE = stringPreferencesKey("locationZone")
        val APP_DESIGN = stringPreferencesKey("appDesign")
        val ASK_ON_ZONE_CHANGE = booleanPreferencesKey("askOnZoneChange")
        val ONBOARDING_DONE = booleanPreferencesKey("onboardingDone")
    }
}
