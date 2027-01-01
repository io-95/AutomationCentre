package io.github.io95.automationcentre.ui

import androidx.activity.BackEventCompat
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.io95.automationcentre.AutomationCentreApp
import io.github.io95.automationcentre.MainActivity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppNavigationTest {
    @get:Rule(order = 0)
    val onboardingDone = OnboardingDone()

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<MainActivity>()

    /** The first screen appears once the chosen design is read. */
    @Before
    fun waitForStart() = rule.waitUntil(5_000) {
        rule.waitForIdle()
        rule.onAllNodes(hasText("Meine Bildpaare")).fetchSemanticsNodes().isNotEmpty()
    }

    @Test
    fun everyScreenOpensAndLeadsBackToLanding() {
        assertTitle("Meine Bildpaare")

        rule.onNodeWithContentDescription("Einstellungen").performClick()
        assertTitle("Einstellungen")
        rule.onNodeWithText("Über die App").performScrollTo().performClick()
        rule.onNodeWithText("Datenschutz").assertExists()
        rule.onNodeWithContentDescription("Zurück").performClick()
        assertTitle("Einstellungen")
        rule.onNodeWithContentDescription("Zurück").performClick()
        assertTitle("Meine Bildpaare")

        rule.onNodeWithContentDescription("Neues Bildpaar hinzufügen").performClick()
        assertTitle("Neues Bildpaar")
        rule.onNodeWithContentDescription("Abbrechen").performClick()
        assertTitle("Meine Bildpaare")

        val app = rule.activity.application as AutomationCentreApp
        runBlocking { app.pairManager.create("Bergsee", "", "a", "b") }
        rule.waitUntil(5_000) { rule.onAllNodes(hasText("Bergsee")).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Bergsee").performClick()
        rule.waitUntil(5_000) { rule.onAllNodes(hasText("Bearbeiten")).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithContentDescription("Zurück").performClick()
        assertTitle("Meine Bildpaare")
    }

    @Test
    fun systemBackReturnsToLandingAndThenLeavesTheApp() {
        rule.onNodeWithContentDescription("Einstellungen").performClick()
        assertTitle("Einstellungen")
        pressBack()
        assertTitle("Meine Bildpaare")
        pressBack()
        assertTrue(rule.activity.isFinishing)
    }

    @Test
    fun backGestureKeepsTheScreenInPlaceAndThenRemovesItAtOnce() {
        rule.onNodeWithContentDescription("Neues Bildpaar hinzufügen").performClick()
        assertTitle("Neues Bildpaar")
        val before = rule.onNodeWithContentDescription("Abbrechen").getBoundsInRoot()

        rule.mainClock.autoAdvance = false
        val dispatcher = rule.activity.onBackPressedDispatcher
        rule.runOnUiThread { dispatcher.dispatchOnBackStarted(backEvent(0f)) }
        advanceFrames()
        rule.runOnUiThread { dispatcher.dispatchOnBackProgressed(backEvent(0.6f)) }
        advanceFrames()
        assertEquals(before, rule.onNodeWithContentDescription("Abbrechen").getBoundsInRoot())

        rule.runOnUiThread { dispatcher.onBackPressed() }
        advanceFrames()
        rule.onNodeWithText("Neues Bildpaar").assertDoesNotExist()
        assertTitle("Meine Bildpaare")
    }

    private fun advanceFrames() = repeat(4) {
        rule.mainClock.advanceTimeByFrame()
        rule.waitForIdle()
    }

    private fun backEvent(progress: Float) =
        BackEventCompat(touchX = 0f, touchY = 0f, progress = progress, swipeEdge = BackEventCompat.EDGE_LEFT)

    private fun pressBack() = rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }

    private fun assertTitle(title: String) {
        rule.onNodeWithText(title).assertIsDisplayed()
    }
}
