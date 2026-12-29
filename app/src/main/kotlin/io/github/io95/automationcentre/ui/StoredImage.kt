package io.github.io95.automationcentre.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Shows an image of a pair, cropped to the given size. */
@Composable
fun StoredImage(path: String, description: String, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier) {
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val image by produceState<ImageBitmap?>(null, path, width, height) {
            value = withContext(Dispatchers.IO) { decode(path, width, height) }
        }
        image?.let { Image(it, description, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    }
}

/** Decodes no larger than needed, the stored images are as large as the screen. */
private fun decode(path: String, width: Int, height: Int): ImageBitmap? {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, options)
    options.inJustDecodeBounds = false
    options.inSampleSize = minOf(options.outWidth / width, options.outHeight / height).coerceAtLeast(1)
    return BitmapFactory.decodeFile(path, options)?.asImageBitmap()
}
