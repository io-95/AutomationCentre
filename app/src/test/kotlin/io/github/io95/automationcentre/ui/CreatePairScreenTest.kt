package io.github.io95.automationcentre.ui

import android.app.WallpaperManager
import android.graphics.Color
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import io.github.io95.automationcentre.AutomationCentreApp
import io.github.io95.automationcentre.testImage
import java.io.File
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
class CreatePairScreenTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    /** What the photo picker returns next, null means cancelled. */
    private var picked: Uri? = null
    private var closed = false

    private val app get() = rule.activity.application as AutomationCentreApp

    @Before
    fun showScreen() {
        rule.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides FakeActivityResults { picked }) {
                AppTheme { CreatePairScreen(onClose = { closed = true }) }
            }
        }
    }

    @Test
    fun savesOnlyWithBothImagesAndTitle() {
        save().assertIsNotEnabled()
        choose("Helles Bild")
        save().assertIsNotEnabled()
        choose("Dunkles Bild")
        save().assertIsNotEnabled()
        rule.onNodeWithText("Titel").performTextInput("  ")
        save().assertIsNotEnabled()
        rule.onNodeWithText("Titel").performTextReplacement("Bergsee ")
        assertFalse(closed)

        save().assertIsEnabled().performScrollTo().performClick()
        waitUntil { exists("Als Hintergrund festlegen?") }
        save().assertIsNotEnabled()
        rule.onNodeWithText("Später").performClick()
        waitUntil { closed }

        val pair = runBlocking { app.pairManager.pairs.first() }.single()
        assertFalse(pair.active)
        assertEquals("Bergsee", pair.title)
        assertEquals("", pair.description)
        closeScreen()
        assertEquals(setOf(File(pair.lightImagePath), File(pair.darkImagePath)), storedFiles())
    }

    @Test
    fun newPairCanBecomeTheWallpaperRightAway() {
        savePair()
        waitUntil { exists("Als Hintergrund festlegen?") }
        rule.onNodeWithText("Zur Vorschau").performClick()
        waitUntil { closed && runBlocking { app.pairManager.activePair.first() } != null }
        assertEquals(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER, shadowOf(app).nextStartedActivity.action)
    }

    @Test
    fun nothingIsAskedIfTheAppIsTheWallpaperAlready() {
        setLiveWallpaper(app)
        savePair()
        waitUntil { closed }
        rule.onNodeWithText("Als Hintergrund festlegen?").assertDoesNotExist()
    }

    private fun savePair() {
        choose("Helles Bild")
        choose("Dunkles Bild")
        rule.onNodeWithText("Titel").performTextInput("Bergsee")
        save().performScrollTo().performClick()
    }

    private fun waitUntil(condition: () -> Boolean) = rule.waitUntil(5_000) {
        rule.waitForIdle()
        condition()
    }

    @Test
    fun descriptionStopsAt120Characters() {
        val field = rule.onNodeWithText("Beschreibung (optional)")

        field.performTextInput("a".repeat(119) + "🌅b")
        rule.onNodeWithText("119 / 120").assertExists()

        field.performTextReplacement("b".repeat(200))
        rule.onNodeWithText("b".repeat(120)).assertExists()
        rule.onNodeWithText("120 / 120").assertExists()
    }

    @Test
    fun cancelledSelectionLeavesTheSlotEmpty() {
        picked = null
        chooseButton("Helles Bild").performClick()

        chooseButton("Helles Bild").assertExists()
        rule.onNodeWithText("Bild nicht verwendbar").assertDoesNotExist()
        assertEquals(emptySet<File>(), storedFiles())
    }

    @Test
    fun unusableImageShowsDialogAndLetsChooseAnother() {
        picked = Uri.fromFile(File(app.cacheDir, "broken.jpg").apply { writeText("not an image") })
        chooseButton("Helles Bild").performClick()
        rule.waitUntil(5_000) { exists("Bild nicht verwendbar") }

        picked = image()
        rule.onNodeWithText("Anderes Bild wählen").performClick()
        rule.waitUntil(5_000) { existsDescription("Helles Bild ändern") }
        rule.onNodeWithText("Bild nicht verwendbar").assertDoesNotExist()
    }

    @Test
    fun replacedAndUnsavedCopiesAreDeleted() {
        choose("Helles Bild")
        val first = storedFiles().single()

        picked = image()
        rule.onNodeWithContentDescription("Helles Bild ändern").performClick()
        rule.waitUntil(5_000) { storedFiles().size == 1 && first !in storedFiles() }

        closeScreen()
        rule.waitUntil(5_000) { storedFiles().isEmpty() }
    }

    private fun choose(label: String) {
        picked = image()
        chooseButton(label).performClick()
        rule.waitUntil(5_000) { existsDescription("$label ändern") }
    }

    private fun image() = Uri.fromFile(testImage(Color.BLUE))

    private fun closeScreen() = rule.runOnUiThread { rule.activity.viewModelStore.clear() }

    private fun chooseButton(label: String) = rule.onNodeWithContentDescription("$label aus Galerie wählen")

    private fun save() = rule.onNodeWithText("Speichern")

    private fun exists(text: String) =
        rule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()

    private fun existsDescription(text: String) =
        rule.onAllNodes(hasContentDescription(text)).fetchSemanticsNodes().isNotEmpty()

    // Robolectric creates an empty file when the preview decodes an image that was just deleted, Android does not
    private fun storedFiles(): Set<File> =
        File(app.createDeviceProtectedStorageContext().filesDir, "images").listFiles().orEmpty()
            .filter { it.length() > 0 }.toSet()
}
