package io.github.io95.automationcentre

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxhdpi") // 1080 x 2400 pixels
class ImageStorageTest {
    private val context = RuntimeEnvironment.getApplication()
    private val storage = ImageStorage(context)

    @Test
    fun copiesJpgPngAndWebp() {
        for (format in listOf(
            Bitmap.CompressFormat.JPEG,
            Bitmap.CompressFormat.PNG,
            Bitmap.CompressFormat.WEBP_LOSSY,
        )) {
            val copy = copy(image(400, 300, format))

            assertEquals("$format", 400 to 300, copy.width to copy.height)
            assertColor("$format left", Color.RED, copy[50, 150])
            assertColor("$format right", Color.BLUE, copy[350, 150])
        }
    }

    @Test
    fun turnsPortraitPhotosUpright() {
        // Camera turned: the left half of the stored image is the top (90) or bottom (270) of the photo
        for ((orientation, top) in listOf(
            ExifInterface.ORIENTATION_ROTATE_90 to Color.RED,
            ExifInterface.ORIENTATION_ROTATE_270 to Color.BLUE,
            ExifInterface.ORIENTATION_TRANSPOSE to Color.RED,
            ExifInterface.ORIENTATION_TRANSVERSE to Color.BLUE,
        )) {
            val photo = image(400, 300)
            ExifInterface(photo).apply {
                setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
                saveAttributes()
            }

            val copy = copy(photo)

            assertEquals("$orientation", 300 to 400, copy.width to copy.height)
            assertColor("$orientation", top, copy[150, 50])
        }
    }

    @Test
    fun shrinksHugePhotosButStillFillsTheScreen() {
        val copy = copy(image(9000, 12000))

        assertTrue("${copy.width}x${copy.height}", copy.width in 1080..3000 && copy.height in 2400..4000)
        assertEquals(0.75f, copy.width.toFloat() / copy.height, 0.01f)
    }

    @Test
    fun unreadableImageFailsAndLeavesNoFile() {
        val broken = File(context.cacheDir, "broken.jpg").apply { writeText("not an image") }
        val headerOnly = File(context.cacheDir, "cut.png").apply {
            writeBytes(image(400, 300, Bitmap.CompressFormat.PNG).readBytes().copyOf(40))
        }

        for (file in listOf(broken, headerOnly, File(context.cacheDir, "missing.jpg"))) {
            assertThrows(file.name, IOException::class.java) { copy(file) }
        }
        assertEquals(emptyList<File>(), storedFiles())
    }

    @Test
    fun deletesOnlyTheGivenImages() = runBlocking {
        val (light, dark, other) = List(3) { storage.copy(Uri.fromFile(image(40, 30))) }

        storage.delete(light, dark)

        assertEquals(listOf(File(other)), storedFiles())
    }

    /** Left half red, right half blue. */
    private fun image(width: Int, height: Int, format: Bitmap.CompressFormat = Bitmap.CompressFormat.JPEG): File {
        val bitmap = createBitmap(width, height)
        bitmap.eraseColor(Color.RED)
        Canvas(bitmap).apply {
            clipRect(width / 2, 0, width, height)
            drawColor(Color.BLUE)
        }
        val file = File.createTempFile("image", null, context.cacheDir)
        file.outputStream().use { bitmap.compress(format, 100, it) }
        bitmap.recycle()
        return file
    }

    private fun copy(file: File): Bitmap =
        BitmapFactory.decodeFile(runBlocking { storage.copy(Uri.fromFile(file)) })

    private fun storedFiles(): List<File> =
        File(context.createDeviceProtectedStorageContext().filesDir, "images").listFiles().orEmpty().toList()

    private fun assertColor(message: String, expected: Int, actual: Int) {
        for (channel in listOf(Color::red, Color::green, Color::blue)) {
            assertEquals(message, channel(expected).toFloat(), channel(actual).toFloat(), 12f)
        }
    }
}
