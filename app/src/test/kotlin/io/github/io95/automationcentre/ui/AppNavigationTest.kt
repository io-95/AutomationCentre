package io.github.io95.automationcentre.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.io95.automationcentre.MainActivity
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppNavigationTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun everyScreenOpensAndLeadsBackToLanding() {
        assertTitle("Meine Bildpaare")

        rule.onNodeWithContentDescription("Einstellungen").performClick()
        assertTitle("Einstellungen")
        rule.onNodeWithContentDescription("Zurück").performClick()
        assertTitle("Meine Bildpaare")

        rule.onNodeWithContentDescription("Neues Bildpaar hinzufügen").performClick()
        assertTitle("Neues Bildpaar")
        rule.onNodeWithContentDescription("Abbrechen").performClick()
        assertTitle("Meine Bildpaare")

        rule.onNodeWithText("Detailansicht öffnen").performClick()
        assertTitle("Detailansicht")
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

    private fun pressBack() = rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }

    private fun assertTitle(title: String) {
        rule.onNodeWithText(title).assertIsDisplayed()
    }
}
