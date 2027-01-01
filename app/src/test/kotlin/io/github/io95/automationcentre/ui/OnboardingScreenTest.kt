package io.github.io95.automationcentre.ui

import android.app.WallpaperManager
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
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

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
class OnboardingScreenTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val app get() = rule.activity.application as AutomationCentreApp

    @Before
    fun waitForStart() = waitForStep(1)

    @Test
    fun allStepsLeadToTheFirstPairAndNeverAppearAgain() {
        click("Los geht’s")
        waitForStep(2)
        chooseCity()
        waitForStep(3)

        click("Zur Vorschau")
        assertEquals(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER, shadowOf(app).nextStartedActivity.action)
        returnFromPreview(wallpaperSet = true)
        waitForStep(4)

        click("Erstes Paar anlegen")
        waitFor("Neues Bildpaar")
        pressBack()
        waitFor("Noch keine Bildpaare")
        rule.onNodeWithText("Standort fehlt").assertDoesNotExist()

        rule.waitUntil(5_000) { runBlocking { app.settings.onboardingDone.first() } }
        rule.activityRule.scenario.recreate()
        waitFor("Noch keine Bildpaare")
        pressBack()
        assertTrue(rule.activity.isFinishing)
    }

    @Test
    fun skippingLeadsToTheLandingScreenWithoutLocation() {
        click("Los geht’s")
        waitForStep(2)
        click("Überspringen")
        waitForStep(4)
        rule.onNodeWithText("Überspringen").assertDoesNotExist()
        assertFalse(runBlocking { app.settings.onboardingDone.first() })

        click("Später")
        waitFor("Standort fehlt")
        rule.onNodeWithText("Meine Bildpaare").assertIsDisplayed()
    }

    @Test
    fun cancelledPreviewStaysAndCanBeOpenedAgain() {
        click("Los geht’s")
        waitForStep(2)
        chooseCity()
        waitForStep(3)
        click("Zur Vorschau")
        returnFromPreview(wallpaperSet = false)
        rule.onNodeWithText("Einmal als Hintergrund festlegen").assertExists()

        click("Zur Vorschau")
        returnFromPreview(wallpaperSet = true)
        waitForStep(4)
    }

    @Test
    fun backShowsFinishedStepsAgainAndThenLeavesTheApp() {
        setLiveWallpaper(app)
        click("Los geht’s")
        waitForStep(2)
        chooseCity()
        waitForStep(3)
        click("Überspringen")
        waitForStep(4)
        for (step in 3 downTo 1) {
            pressBack()
            shadowOf(Looper.getMainLooper()).idle()
            waitForStep(step)
        }
        pressBack()
        assertTrue(rule.activity.isFinishing)
    }

    private fun chooseCity() {
        click("Stadt selbst wählen")
        rule.onNode(hasSetTextAction()).performTextInput("Bergen")
        waitFor("Norwegen")
        click("Norwegen")
        click("Übernehmen")
    }

    private fun returnFromPreview(wallpaperSet: Boolean) {
        rule.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        if (wallpaperSet) setLiveWallpaper(app)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
    }

    private fun click(text: String) = rule.onNodeWithText(text).performClick()

    private fun pressBack() = rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }

    private fun waitForStep(step: Int) = rule.waitUntil(10_000) {
        rule.waitForIdle()
        rule.onAllNodes(hasContentDescription("Schritt $step von 4")).fetchSemanticsNodes().isNotEmpty()
    }

    private fun waitFor(text: String) = rule.waitUntil(10_000) {
        rule.waitForIdle()
        rule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
    }
}
