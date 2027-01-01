package io.github.io95.automationcentre.ui

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import io.github.io95.automationcentre.AppLocation
import io.github.io95.automationcentre.AutomationCentreApp
import java.time.Instant
import java.util.TimeZone
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class ZoneChangeQuestionTest {
    @get:Rule(order = 0)
    val onboardingDone = OnboardingDone()

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val app get() = rule.activity.application as AutomationCentreApp
    private val home = TimeZone.getDefault()
    private val requested = mutableListOf<Any?>()

    @Before
    fun openApp() {
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Berlin"))
        runBlocking { app.settings.setLocation(AppLocation("Berlin", 52.52, 13.41, Instant.now())) }
        rule.setContent {
            // Every permission is refused
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides FakeActivityResults(requested::add) { false }) {
                AppTheme { AppNavigation(app.settings) }
            }
        }
        waitFor("Meine Bildpaare")
    }

    @After
    fun restoreZone() = TimeZone.setDefault(home)

    @Test
    fun laterKeepsTheLocationUntilTheNextChange() {
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        travelTo("Asia/Tokyo")
        waitInBackgroundUntil { notifications() == listOf("Standort aktualisieren?") }

        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        waitFor("Neue Zeitzone erkannt")
        rule.onNodeWithText("Später").performClick()
        waitUntil { !exists("Neue Zeitzone erkannt") && notifications().isEmpty() }
        assertEquals("Berlin", location())
        waitUntil { requested == listOf<Any?>(Manifest.permission.POST_NOTIFICATIONS) }

        travelTo("Europe/Berlin")
        waitFor("Neue Zeitzone erkannt")
    }

    @Test
    fun updatingLeadsToANewLocation() {
        travelTo("Europe/Oslo")
        waitFor("Neue Zeitzone erkannt")
        rule.onNodeWithText("Aktualisieren").performClick()
        waitFor("Stadt wählen")
        rule.onNodeWithText("Neue Zeitzone erkannt").assertDoesNotExist()

        rule.onNode(hasSetTextAction()).performTextInput("Bergen")
        waitFor("Norwegen")
        rule.onNodeWithText("Norwegen").performClick()
        rule.onNodeWithText("Übernehmen").performClick()
        waitUntil { location() == "Bergen" }
        rule.waitForIdle()
        rule.onNodeWithText("Neue Zeitzone erkannt").assertDoesNotExist()
    }

    @Test
    fun nothingIsAskedWhenSwitchedOff() {
        runBlocking { app.settings.setAskOnZoneChange(false) }
        travelTo("Asia/Tokyo")
        repeat(20) { idle() }
        assertEquals(emptyList<String>(), notifications())
        rule.onNodeWithText("Neue Zeitzone erkannt").assertDoesNotExist()

        // Switching it on again is when the notification is needed
        rule.onNodeWithContentDescription("Einstellungen").performClick()
        waitFor("Bei Zeitzonenwechsel fragen")
        rule.onNodeWithText("Bei Zeitzonenwechsel fragen").performClick()
        waitUntil { requested == listOf<Any?>(Manifest.permission.POST_NOTIFICATIONS) }
        waitFor("Neue Zeitzone erkannt")
    }

    /** Compose does not get idle while the activity is stopped. */
    private fun waitInBackgroundUntil(condition: () -> Boolean) {
        val end = System.nanoTime() + 10_000_000_000
        while (!condition()) {
            check(System.nanoTime() < end) { "Not reached" }
            idle()
        }
    }

    private fun idle() {
        Thread.sleep(20)
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun travelTo(zone: String) {
        TimeZone.setDefault(TimeZone.getTimeZone(zone))
        app.sendBroadcast(Intent(Intent.ACTION_TIMEZONE_CHANGED))
    }

    private fun notifications(): List<String> =
        shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications
            .map { it.extras.getString(Notification.EXTRA_TITLE).orEmpty() }

    private fun location() = runBlocking { app.settings.location.first() }?.name

    private fun exists(text: String) = rule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()

    private fun waitFor(text: String) = waitUntil { exists(text) }

    private fun waitUntil(condition: () -> Boolean) = rule.waitUntil(10_000) {
        rule.waitForIdle()
        condition()
    }
}
