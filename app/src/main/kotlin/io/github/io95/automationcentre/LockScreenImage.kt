package io.github.io95.automationcentre

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.util.Log
import java.io.IOException

/**
 * These do not show live wallpapers of other apps on the lock screen, at least on some devices.
 * shortcut: Android does not tell which devices are affected, add manufacturers as they are reported.
 */
private val BlockingManufacturers = setOf("huawei", "vivo", "xiaomi")

/** Where this is true the app has to put the image itself on the lock screen, which replaces the one that was there. */
fun lockScreenNeedsImage() = Build.MANUFACTURER.lowercase() in BlockingManufacturers

fun setLockScreenImage(context: Context, image: Bitmap) {
    val manager = WallpaperManager.getInstance(context)
    // Nothing to replace as long as the app is only in the preview or was replaced by another wallpaper
    if (manager.wallpaperInfo?.packageName != context.packageName) return
    try {
        manager.setBitmap(image, null, false, WallpaperManager.FLAG_LOCK)
    } catch (e: IOException) {
        Log.w("LockScreenImage", "The lock screen keeps the old image", e)
    }
}
