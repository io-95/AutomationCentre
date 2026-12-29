package io.github.io95.automationcentre

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.hardware.display.DisplayManager
import android.net.Uri
import android.view.Display
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.UUID
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ImageStorage(private val context: Context) {
    /** Device-protected, so the wallpaper can read it after a restart before the first unlock. */
    private val directory = File(context.createDeviceProtectedStorageContext().filesDir, "images")

    /** Copies the image, upright and scaled to screen size, and returns the path of the copy. */
    @Throws(IOException::class)
    suspend fun copy(uri: Uri): String = withContext(Dispatchers.IO) {
        val bitmap = decode(uri)
        directory.mkdirs()
        val file = File(directory, "${UUID.randomUUID()}.jpg")
        try {
            val written = file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
            if (!written) throw IOException("Could not write $file")
        } catch (e: IOException) {
            file.delete()
            throw e
        }
        file.path
    }

    suspend fun delete(vararg paths: String) = withContext(Dispatchers.IO) {
        paths.forEach { File(it).delete() }
    }

    private fun decode(uri: Uri): Bitmap {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open(uri) { BitmapFactory.decodeStream(it, null, options) }
        if (options.outWidth <= 0 || options.outHeight <= 0) throw IOException("Not an image: $uri")

        val maxPixels = maxPixels()
        val pixels = options.outWidth.toLong() * options.outHeight
        options.inJustDecodeBounds = false
        options.inSampleSize = 1
        // Shrinks while reading, so a huge photo never sits in memory at full size
        while (pixels / options.inSampleSize / options.inSampleSize > 2 * maxPixels) options.inSampleSize *= 2
        val bitmap = open(uri) { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IOException("Unreadable image: $uri")

        val exif = open(uri) { ExifInterface(it) }
        val scale = sqrt(maxPixels.toFloat() / (bitmap.width * bitmap.height)).coerceAtMost(1f)
        val matrix = Matrix().apply {
            setScale(if (exif.isFlipped) -scale else scale, scale)
            postRotate(exif.rotationDegrees.toFloat())
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    /** Enough for images up to 16:9 to fill the screen upright and sideways. */
    private fun maxPixels(): Long {
        val mode = context.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY).mode
        val longSide = maxOf(mode.physicalWidth, mode.physicalHeight).toLong()
        return longSide * longSide * 16 / 9
    }

    private fun <T> open(uri: Uri, read: (InputStream) -> T): T = try {
        val stream = context.contentResolver.openInputStream(uri) ?: throw IOException("Could not open $uri")
        stream.use(read)
    } catch (e: SecurityException) {
        throw IOException("No access to $uri", e)
    }
}

/** Reads a stored image no larger than needed to fill the given size. Null if it is missing or broken. */
fun decodeImage(path: String, width: Int, height: Int): Bitmap? {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, options)
    options.inJustDecodeBounds = false
    options.inSampleSize = minOf(options.outWidth / width, options.outHeight / height).coerceAtLeast(1)
    return BitmapFactory.decodeFile(path, options)
}
