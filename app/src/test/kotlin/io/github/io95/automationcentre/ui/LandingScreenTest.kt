package io.github.io95.automationcentre.ui

import android.app.WallpaperManager
import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.core.content.IntentCompat
import androidx.lifecycle.Lifecycle
import io.github.io95.automationcentre.AppLocation
import io.github.io95.automationcentre.AutomationCentreApp
import io.github.io95.automationcentre.DayNightWallpaperService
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
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
class LandingScreenTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var creating = false

    private val app get() = rule.activity.application as AutomationCentreApp

    @Before
    fun showScreen() = rule.setContent {
        CompositionLocalProvider(LocalActivityResultRegistryOwner provides FakeActivityResults { false }) {
            AppTheme { LandingScreen(onOpenSettings = {}, onOpenDetail = {}, onCreatePair = { creating = true }) }
        }
    }

    @Test
    fun withoutPairsItOffersToCreateTheFirst() {
        waitFor("Noch keine Bildpaare")
        waitFor("Standort fehlt") // Appears last and moves the button
        rule.onNodeWithText("Erstes Paar anlegen").performClick()
        assertTrue(creating)
    }

    @Test
    fun switchingOnePairOnSwitchesTheOthersOff() {
        createPairs()

        switch("Bergsee").assertIsOff().performClick()
        waitUntilActive("Bergsee")
        switch("Bergsee").assertIsOn()

        switch("Wüste").performClick()
        waitUntilActive("Wüste")
        switch("Bergsee").assertIsOff()
        switch("Wüste").assertIsOn()

        switch("Wüste").performClick()
        waitUntilActive(null)
        switch("Wüste").assertIsOff()
    }

    @Test
    fun deletingAsksFirstAndRemovesTheImages() {
        val images = createPairs()

        rule.onNodeWithContentDescription("Bergsee löschen").performClick()
        rule.onNodeWithText("„Bergsee“ und beide Bilder", substring = true).assertExists()
        rule.onNodeWithText("Abbrechen").performClick()
        assertEquals(listOf("Bergsee", "Wüste"), pairs().map { it.title })
        assertTrue(images.all { it.length() > 0 })

        rule.onNodeWithContentDescription("Bergsee löschen").performClick()
        rule.onNodeWithText("Löschen").performClick()
        rule.waitUntil(5_000) {
            rule.waitForIdle()
            // Not exists(), see storedFiles() in CreatePairScreenTest
            images.none { it.length() > 0 }
        }

        assertEquals(listOf("Wüste"), pairs().map { it.title })
        rule.onNodeWithText("Bergsee").assertDoesNotExist()
        rule.onNodeWithText("Paar löschen?").assertDoesNotExist()
    }

    @Test
    fun missingLocationCanBeAddedRightHere() {
        createPairs()
        waitFor("Standort fehlt")

        // The permission is refused, so the city dialog follows
        rule.onNodeWithText("Standort erlauben").performClick()
        rule.onNode(hasSetTextAction()).performTextInput("Bergen")
        waitFor("Norwegen")
        rule.onNodeWithText("Norwegen").performClick()
        rule.onNodeWithText("Übernehmen").performClick()

        waitFor("Nächster Wechsel: Sonnen")
        rule.onNodeWithText("Bergen · Kein Paar ist aktiv").assertExists()
        rule.onNodeWithText("Standort fehlt").assertDoesNotExist()
    }

    @Test
    fun activePairIsNamedNextToTheNextSwitch() {
        createPairs()
        runBlocking {
            app.settings.setLocation(AppLocation("Berlin", 52.52, 13.41, Instant.now()))
            app.pairManager.activate(app.pairManager.pairs.first().first().id)
        }
        waitFor("Berlin · Paar „Bergsee“ ist aktiv")
    }

    @Test
    fun hintLeadsToThePreviewUntilTheAppIsTheWallpaper() {
        createPairs()
        rule.onNodeWithText("Nicht als Hintergrund festgelegt").assertExists()

        rule.onNodeWithText("Zur Vorschau").performClick()
        val preview = shadowOf(app).nextStartedActivity
        assertEquals(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER, preview.action)
        val component = ComponentName(app, DayNightWallpaperService::class.java)
        assertEquals(
            component,
            IntentCompat.getParcelableExtra(
                preview,
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                ComponentName::class.java,
            ),
        )

        rule.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        setLiveWallpaper(app)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
        rule.onNodeWithText("Nicht als Hintergrund festgelegt").assertDoesNotExist()
    }

    @Test
    fun deletingTheLastPairRemovesTheLiveWallpaper() {
        createPairs()
        setLiveWallpaper(app)
        val manager = WallpaperManager.getInstance(app)

        rule.onNodeWithContentDescription("Bergsee löschen").performClick()
        rule.onNodeWithText("Löschen").performClick()
        rule.waitUntil(5_000) { rule.waitForIdle(); pairs().size == 1 }
        assertEquals(app.packageName, manager.wallpaperInfo?.packageName)

        rule.onNodeWithContentDescription("Wüste löschen").performClick()
        rule.onNodeWithText("Löschen").performClick()
        rule.waitUntil(5_000) { rule.waitForIdle(); manager.wallpaperInfo == null }
    }

    /** Returns the images of the first pair. */
    private fun createPairs(): List<File> {
        val images = List(2) { File.createTempFile("image", null).apply { writeText("image") } }
        runBlocking {
            app.pairManager.create("Bergsee", "Ruhiger See vor den Alpen", images[0].path, images[1].path)
            app.pairManager.create("Wüste", "", "c", "d")
        }
        waitFor("Wüste")
        // Both hints appear above the pairs and move them
        waitFor("Standort fehlt")
        waitFor("Nicht als Hintergrund festgelegt")
        return images
    }

    private fun switch(title: String) = rule.onNode(isToggleable() and hasContentDescription(title))

    private fun waitUntilActive(title: String?) = rule.waitUntil(5_000) {
        rule.waitForIdle()
        val on = rule.onAllNodes(isToggleable() and isOn()).fetchSemanticsNodes()
            .map { it.config[SemanticsProperties.ContentDescription].single() }
        on == listOfNotNull(title) && pairs().filter { it.active }.map { it.title } == on
    }

    private fun waitFor(text: String) = rule.waitUntil(10_000) {
        rule.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun pairs() = runBlocking { app.pairManager.pairs.first() }
}
