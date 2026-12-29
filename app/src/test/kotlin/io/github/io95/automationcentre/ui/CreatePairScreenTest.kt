package io.github.io95.automationcentre.ui

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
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
import androidx.core.app.ActivityOptionsCompat
import androidx.core.graphics.createBitmap
import io.github.io95.automationcentre.AutomationCentreApp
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
        val registryOwner = object : ActivityResultRegistryOwner {
            override val activityResultRegistry = object : ActivityResultRegistry() {
                override fun <I, O> onLaunch(
                    requestCode: Int,
                    contract: ActivityResultContract<I, O>,
                    input: I,
                    options: ActivityOptionsCompat?,
                ) {
                    dispatchResult(requestCode, picked)
                }
            }
        }
        rule.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides registryOwner) {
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
        rule.waitUntil(5_000) {
            rule.waitForIdle()
            closed
        }

        val pair = runBlocking { app.pairManager.pairs.first() }.single()
        assertEquals("Bergsee", pair.title)
        assertEquals("", pair.description)
        closeScreen()
        assertEquals(setOf(File(pair.lightImagePath), File(pair.darkImagePath)), storedFiles())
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

    private fun image(): Uri {
        val file = File.createTempFile("photo", ".jpg", app.cacheDir)
        val bitmap = createBitmap(300, 400).apply { eraseColor(Color.BLUE) }
        file.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)) }
        return Uri.fromFile(file)
    }

    private fun closeScreen() = rule.runOnUiThread { rule.activity.viewModelStore.clear() }

    private fun chooseButton(label: String) = rule.onNodeWithContentDescription("$label aus Galerie wählen")

    private fun save() = rule.onNodeWithText("Speichern")

    private fun exists(text: String) =
        rule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()

    private fun existsDescription(text: String) =
        rule.onAllNodes(hasContentDescription(text)).fetchSemanticsNodes().isNotEmpty()

    private fun storedFiles(): Set<File> =
        File(app.createDeviceProtectedStorageContext().filesDir, "images").listFiles().orEmpty().toSet()
}
