package io.github.io95.automationcentre.ui

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.io95.automationcentre.DayNightWallpaperService
import io.github.io95.automationcentre.R

/** Only visible while Android shows another wallpaper. */
@Composable
fun WallpaperHint() {
    val context = LocalContext.current
    var isSet by remember { mutableStateOf(true) }
    // The wallpaper changes outside of the app, so look again on every return
    LifecycleResumeEffect(context) {
        isSet = isLiveWallpaper(context)
        onPauseOrDispose {}
    }
    if (!isSet) {
        HintCard(
            icon = R.drawable.ic_image,
            title = stringResource(R.string.wallpaper_not_set_title),
            text = stringResource(R.string.wallpaper_not_set_text),
        ) {
            Button(onClick = { openWallpaperPreview(context) }) { Text(stringResource(R.string.open_wallpaper_preview)) }
        }
    }
}

private fun isLiveWallpaper(context: Context): Boolean =
    WallpaperManager.getInstance(context).wallpaperInfo?.packageName == context.packageName

private fun openWallpaperPreview(context: Context) {
    context.startActivity(
        Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
            WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
            ComponentName(context, DayNightWallpaperService::class.java),
        ),
    )
}
