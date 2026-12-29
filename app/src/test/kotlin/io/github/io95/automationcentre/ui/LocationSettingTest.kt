package io.github.io95.automationcentre.ui

import android.location.Location
import android.location.LocationManager
import android.os.Looper
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import io.github.io95.automationcentre.AutomationCentreApp
import java.io.File
import java.time.Duration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class LocationSettingTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var granted = false

    private val app get() = rule.activity.application as AutomationCentreApp
    private val manager get() = shadowOf(app.getSystemService(LocationManager::class.java))

    @Before
    fun showSetting() = rule.setContent {
        CompositionLocalProvider(LocalActivityResultRegistryOwner provides FakeActivityResults { granted }) {
            AppTheme { LocationSetting() }
        }
    }

    @Test
    fun refusalLeadsToCityChoice() {
        rule.onNodeWithText("Noch nicht festgelegt").performClick()
        rule.onNodeWithText("Ohne Standortfreigabe", substring = true).assertExists()
        rule.onNodeWithText("Übernehmen").assertIsNotEnabled()

        rule.onNode(hasSetTextAction()).performTextInput("Bergen")
        waitFor("Norwegen")
        rule.onNodeWithText("Übernehmen").assertIsNotEnabled()
        rule.onNodeWithText("Norwegen").performClick()
        rule.onNodeWithText("Übernehmen").performClick()

        waitFor("Bergen · zuletzt aktualisiert")
        rule.onNodeWithText("Stadt wählen").assertDoesNotExist()
        val location = savedLocation()!!
        assertEquals(60.39, location.latitude, 0.0)
        assertEquals(5.32, location.longitude, 0.0)
        // Readable for the wallpaper before the first unlock
        assertTrue(File(app.createDeviceProtectedStorageContext().filesDir, "settings.preferences_pb").exists())
    }

    @Test
    fun grantedLocationIsAskedOnceAndNamedAfterTheNearestCity() {
        manager.setProviderEnabled(LocationManager.NETWORK_PROVIDER, true)
        granted = true

        rule.onNodeWithText("Noch nicht festgelegt").performClick()
        waitFor("Wird ermittelt")
        manager.simulateLocation(potsdam(LocationManager.NETWORK_PROVIDER))

        waitFor("Potsdam · zuletzt aktualisiert")
        assertEquals(52.4, savedLocation()!!.latitude, 0.0)
        assertEquals(emptyList<Any>(), manager.getLocationRequests(LocationManager.NETWORK_PROVIDER))
    }

    @Test
    fun satellitesAreEnoughWithoutWifiAndMobileData() {
        manager.setProviderEnabled(LocationManager.NETWORK_PROVIDER, true)
        manager.setProviderEnabled(LocationManager.GPS_PROVIDER, true)
        granted = true

        rule.onNodeWithText("Noch nicht festgelegt").performClick()
        waitFor("Wird ermittelt")
        manager.simulateLocation(potsdam(LocationManager.GPS_PROVIDER))

        waitFor("Potsdam · zuletzt aktualisiert")
        assertEquals(emptyList<Any>(), manager.getLocationRequests(LocationManager.NETWORK_PROVIDER))
    }

    @Test
    fun recentLocationIsUsedIfNothingAnswers() {
        noAnswerWithLastLocationFrom(Duration.ofHours(2))
        waitFor("Potsdam · zuletzt aktualisiert")
    }

    @Test
    fun oldLocationIsNotUsed() {
        noAnswerWithLastLocationFrom(Duration.ofDays(2))
        waitFor("Dein Standort konnte nicht ermittelt werden")
        assertNull(savedLocation())
    }

    private fun noAnswerWithLastLocationFrom(age: Duration) {
        manager.setProviderEnabled(LocationManager.NETWORK_PROVIDER, true)
        val last = potsdam(LocationManager.NETWORK_PROVIDER).apply { time -= age.toMillis() }
        // As old as [age] for the clock since boot too, otherwise it would count as current
        last.elapsedRealtimeNanos -= age.toNanos()
        manager.simulateLocation(last)
        granted = true

        rule.onNodeWithText("Noch nicht festgelegt").performClick()
        waitFor("Wird ermittelt")
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMinutes(1))
    }

    @Test
    fun switchedOffLocationLeadsToCityChoice() {
        for (provider in listOf("fused", LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)) {
            manager.setProviderEnabled(provider, false)
        }
        granted = true

        rule.onNodeWithText("Noch nicht festgelegt").performClick()
        waitFor("Dein Standort konnte nicht ermittelt werden")
        rule.onNodeWithText("Abbrechen").performClick()

        rule.onNodeWithText("Noch nicht festgelegt").assertExists()
        assertNull(savedLocation())
    }

    private fun potsdam(provider: String) = Location(provider).apply {
        latitude = 52.4
        longitude = 13.1
        time = System.currentTimeMillis()
        elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
    }

    private fun waitFor(text: String) = rule.waitUntil(10_000) {
        rule.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun savedLocation() = runBlocking { app.settings.location.first() }
}
