package io.github.io95.automationcentre

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.graphics.createBitmap
import java.io.File

/** A small photo in one color. */
fun testImage(color: Int): File {
    val file = File.createTempFile("photo", ".jpg")
    val bitmap = createBitmap(300, 400).apply { eraseColor(color) }
    file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)) }
    // Robolectric crashes if the very first images are read by several threads at once
    checkNotNull(BitmapFactory.decodeFile(file.path))
    return file
}
