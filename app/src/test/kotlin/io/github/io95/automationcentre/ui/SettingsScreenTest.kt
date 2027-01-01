package io.github.io95.automationcentre.ui

import android.app.WallpaperManager
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.graphics.createBitmap
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import io.github.io95.automationcentre.AppDesign
import io.github.io95.automationcentre.AutomationCentreApp
import io.github.io95.automationcentre.MainActivity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
class SettingsScreenTest {
    @get:Rule(order = 0)
    val onboardingDone = OnboardingDone()

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<MainActivity>()

    private val app get() = rule.activity.application as AutomationCentreApp

    @Before
    fun openSettings() {
        waitFor("Meine Bildpaare")
        rule.onNodeWithContentDescription("Einstellungen").performClick()
        waitFor("Wie System")
        waitFor("Bei Zeitzonenwechsel fragen")
    }

    @Test
    fun designChangesAtOnceAndIsStored() {
        assertTrue(hasDarkIconsInStatusBar())
        rule.onNodeWithText("App-Design").performClick()
        inDialog("Wie System").assertIsSelected()

        inDialog("Dunkel").performClick()
        rule.onNodeWithText("Abbrechen").performClick()
        rule.onNodeWithText("Dunkel").assertDoesNotExist()

        rule.onNodeWithText("App-Design").performClick()
        inDialog("Dunkel").performClick()
        rule.onNodeWithText("OK").performClick()
        waitFor("Dunkel")
        assertFalse(hasDarkIconsInStatusBar())
        assertEquals(AppDesign.DARK, runBlocking { app.settings.appDesign.first() })
    }

    @Test
    fun designChangesEverywhereInTheSameFrame() {
        rule.mainClock.autoAdvance = false
        runBlocking { app.settings.setAppDesign(AppDesign.DARK) }
        rule.waitUntil(5_000) {
            rule.mainClock.advanceTimeByFrame()
            !hasDarkIconsInStatusBar()
        }
        val first = screenshot()
        rule.mainClock.advanceTimeBy(2_000)
        assertTrue("Some colors change later than others", first.sameAs(screenshot()))
    }

    @Test
    fun wallpaperStatusIsThereFromTheFirstFrame() {
        rule.onNodeWithContentDescription("Zurück").performClick()
        waitFor("Meine Bildpaare")
        rule.mainClock.autoAdvance = false
        rule.onNodeWithContentDescription("Einstellungen").performClick()
        rule.waitUntil(5_000) {
            rule.mainClock.advanceTimeByFrame()
            rule.onAllNodes(hasText("Live-Hintergrund")).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Nicht festgelegt").assertExists()
    }

    @Test
    fun questionAfterZoneChangeCanBeSwitchedOff() {
        val switch = rule.onNode(isToggleable() and hasText("Bei Zeitzonenwechsel fragen"))
        switch.assertIsOn().performClick()
        rule.waitUntil(5_000) { runBlocking { !app.settings.askOnZoneChange.first() } }
        rule.waitForIdle()
        switch.assertIsOff()
    }

    @Test
    fun wallpaperCanBeSetAgainAndShowsWhereItIsActive() {
        rule.onNodeWithText("Nicht festgelegt").performScrollTo().performClick()
        assertEquals(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER, shadowOf(app).nextStartedActivity.action)

        rule.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        setLiveWallpaper(app)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        // Robolectric always reports a separate lock screen wallpaper, a device does not
        waitFor("Aktiv auf dem Startbildschirm")
    }

    @Test
    fun aboutNamesVersionPrivacyAndCredits() {
        rule.onNodeWithText("Über die App").performScrollTo().performClick()
        waitFor("Datenschutz")
        rule.onNodeWithText("Beim Deinstallieren werden sie gelöscht.", substring = true).assertExists()
        assertEquals("Would come back from the backup", 0, app.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
        rule.onNodeWithText("Version 0.1.0").assertExists()
        rule.onNodeWithText("GeoNames, CC BY 4.0", substring = true).assertExists()
        rule.onNodeWithText("CC BY 4.0 lesen").performScrollTo().performClick()
        assertEquals("creativecommons.org", shadowOf(app).nextStartedActivity.data?.host)
    }

    private fun screenshot(): Bitmap {
        val view = rule.activity.window.decorView
        return createBitmap(view.width, view.height).also { view.draw(Canvas(it)) }
    }

    private fun inDialog(text: String) = rule.onNode(hasText(text) and hasAnyAncestor(isDialog()))

    private fun hasDarkIconsInStatusBar(): Boolean {
        val window = rule.activity.window
        return WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars
    }

    private fun waitFor(text: String) = rule.waitUntil(10_000) {
        rule.waitForIdle()
        rule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
    }
}
