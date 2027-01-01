package io.github.io95.automationcentre.ui

import android.graphics.Color
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import io.github.io95.automationcentre.AppLocation
import io.github.io95.automationcentre.AutomationCentreApp
import io.github.io95.automationcentre.testImage
import java.io.File
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Runs inside the navigation, because the pair is handed over as its argument. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
class DetailScreenTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val app get() = rule.activity.application as AutomationCentreApp
    private lateinit var light: File
    private lateinit var dark: File

    @Before
    fun openDetails() {
        light = testImage(Color.BLUE)
        dark = testImage(Color.BLUE)
        runBlocking {
            app.settings.setOnboardingDone()
            app.pairManager.create("Wüste", "", testImage(Color.BLUE).path, testImage(Color.BLUE).path)
            app.pairManager.activate(app.pairManager.create("Bergsee", "Ruhiger See", light.path, dark.path))
        }
        rule.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides FakeActivityResults { Uri.fromFile(testImage(Color.BLUE)) }) {
                AppTheme { AppNavigation(app.settings) }
            }
        }
        waitFor(hasText("Bergsee"))
        rule.onNodeWithText("Bergsee").performClick()
        waitFor(hasText("Bearbeiten"))
    }

    @Test
    fun showsBothScreensInLightAndDarkAndTheSunTimes() {
        rule.onNodeWithContentDescription("Vorschau Sperrbildschirm, Hell").assertExists()
        rule.onNodeWithContentDescription("Vorschau Startbildschirm, Hell").assertExists()
        rule.onNodeWithText("Dunkel").performClick()
        rule.onNodeWithContentDescription("Vorschau Sperrbildschirm, Dunkel").assertExists()
        rule.onNodeWithContentDescription("Vorschau Startbildschirm, Dunkel").assertExists()

        rule.onNodeWithText("Ruhiger See").assertExists()
        rule.onNodeWithText("Ohne Standort bleibt das helle Bild").assertExists()
        setLatitude(0.0)
        waitFor(hasText("Hell ab Sonnenaufgang", substring = true))
        rule.onNodeWithText("Dunkel ab Sonnenuntergang", substring = true).assertExists()
    }

    @Test
    fun savedChangesReplaceTheOldImage() {
        rule.onNodeWithText("Bearbeiten").performScrollTo().performClick()
        waitFor(hasText("Bildpaar bearbeiten"))
        waitFor(hasContentDescription("Helles Bild ändern"))
        rule.onNode(hasSetTextAction() and hasText("Bergsee")).performTextReplacement("Alpen")
        rule.onNode(hasSetTextAction() and hasText("Ruhiger See")).assertTextContains("Ruhiger See")
        replaceLightImage()
        assertTrue(light.length() > 0)

        rule.onNodeWithText("Speichern").performScrollTo().performClick()
        waitFor(hasText("Bearbeiten"))
        rule.waitUntil(5_000) { light.length() == 0L }

        val pair = pairs().last()
        assertEquals(listOf("Alpen", "Ruhiger See", true), listOf(pair.title, pair.description, pair.active))
        assertEquals(dark.path, pair.darkImagePath)
        assertEquals(setOf(File(pair.lightImagePath)), copies())
        assertTrue(dark.length() > 0)
        assertEquals("Wüste", pairs().first().title)
    }

    @Test
    fun cancelledChangesKeepTheOldImages() {
        rule.onNodeWithText("Bearbeiten").performScrollTo().performClick()
        waitFor(hasContentDescription("Helles Bild ändern"))
        replaceLightImage()

        rule.onNodeWithContentDescription("Abbrechen").performClick()
        waitFor(hasText("Bearbeiten"))
        rule.waitUntil(5_000) { rule.waitForIdle(); copies().isEmpty() }

        assertEquals(light.path, pairs().last().lightImagePath)
        assertTrue(light.length() > 0 && dark.length() > 0)
    }

    @Test
    fun deletingAsksFirstAndReturnsToTheList() {
        rule.onNodeWithText("Löschen").performScrollTo().performClick()
        rule.onNodeWithText("Paar löschen?").assertExists()
        rule.onNode(hasText("Löschen") and hasAnyAncestor(isDialog())).performClick()

        waitFor(hasText("Meine Bildpaare"))
        rule.waitUntil(5_000) { rule.waitForIdle(); light.length() + dark.length() == 0L }
        assertEquals(listOf("Wüste"), pairs().map { it.title })
    }

    private fun replaceLightImage() {
        rule.onNodeWithContentDescription("Helles Bild ändern").performScrollTo().performClick()
        rule.waitUntil(5_000) { copies().size == 1 }
        waitFor(hasContentDescription("Helles Bild ändern"))
    }

    private fun setLatitude(latitude: Double) =
        runBlocking { app.settings.setLocation(AppLocation("Ort", latitude, 13.4, Instant.now())) }

    private fun pairs() = runBlocking { app.pairManager.pairs.first() }

    private fun waitFor(matcher: SemanticsMatcher) =
        rule.waitUntil(10_000) { rule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }

    /** What the app has copied, see storedFiles() in CreatePairScreenTest for the empty files. */
    private fun copies(): Set<File> =
        File(app.createDeviceProtectedStorageContext().filesDir, "images").listFiles().orEmpty()
            .filter { it.length() > 0 }.toSet()
}
