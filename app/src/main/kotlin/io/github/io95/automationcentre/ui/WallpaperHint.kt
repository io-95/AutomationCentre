package io.github.io95.automationcentre.ui

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.io95.automationcentre.DayNightWallpaperService
import io.github.io95.automationcentre.R
import io.github.io95.automationcentre.lockScreenNeedsImage
import java.io.IOException

/** Only visible while Android shows another wallpaper. */
@Composable
fun WallpaperHint() {
    val context = LocalContext.current
    if (rememberWallpaperStatus() == WallpaperStatus.NOT_SET) {
        HintCard(
            icon = R.drawable.ic_image,
            title = stringResource(R.string.wallpaper_not_set_title),
            text = stringResource(R.string.wallpaper_not_set_text),
        ) {
            Button(onClick = { openWallpaperPreview(context) }) { Text(stringResource(R.string.open_wallpaper_preview)) }
        }
    }
}

enum class WallpaperStatus { BOTH, HOME, LOCK, NOT_SET }

@Composable
fun rememberWallpaperStatus(): WallpaperStatus {
    val context = LocalContext.current
    var status by remember { mutableStateOf(readWallpaperStatus(context)) }
    // The wallpaper changes outside of the app, so look again on every return. Comes only after the screen transition.
    LifecycleResumeEffect(context) {
        status = readWallpaperStatus(context)
        onPauseOrDispose {}
    }
    return status
}

private fun readWallpaperStatus(context: Context): WallpaperStatus {
    val manager = WallpaperManager.getInstance(context)
    val home = manager.wallpaperInfo?.packageName == context.packageName
    val lock = when {
        // No wallpaper of its own, so the lock screen shows the one of the home screen
        manager.getWallpaperId(WallpaperManager.FLAG_LOCK) < 0 -> home
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
            manager.getWallpaperInfo(WallpaperManager.FLAG_LOCK)?.packageName == context.packageName
        else -> false
    }
    return when {
        home && lock -> WallpaperStatus.BOTH
        home -> WallpaperStatus.HOME
        lock -> WallpaperStatus.LOCK
        else -> WallpaperStatus.NOT_SET
    }
}

fun openWallpaperPreview(context: Context) {
    context.startActivity(
        Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
            WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
            ComponentName(context, DayNightWallpaperService::class.java),
        ),
    )
}

/** Brings back the default of Android, an app cannot read which wallpaper was there before. */
fun removeLiveWallpaper(context: Context) {
    val manager = WallpaperManager.getInstance(context)
    val status = readWallpaperStatus(context)
    try {
        // The app has put its own image on the lock screen there
        if (status == WallpaperStatus.HOME && lockScreenNeedsImage()) return manager.clear()
        when (status) {
            WallpaperStatus.BOTH -> manager.clear()
            // Before Android 15 clear() would also remove the user's own image from the lock screen
            WallpaperStatus.HOME -> manager.setBitmap(
                manager.getBuiltInDrawable(WallpaperManager.FLAG_SYSTEM)?.toBitmap() ?: return,
                null,
                false,
                WallpaperManager.FLAG_SYSTEM,
            )
            WallpaperStatus.LOCK -> manager.clear(WallpaperManager.FLAG_LOCK)
            WallpaperStatus.NOT_SET -> Unit
        }
    } catch (e: IOException) {
        Log.w("WallpaperHint", "The live wallpaper stays", e)
    }
}
